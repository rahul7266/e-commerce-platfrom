// FILE: src/main/java/com/example/backend/Search/service/SemanticSearchService.java

package com.example.backend.Search.service;

import com.example.backend.Category.entity.Category;
import com.example.backend.Category.repository.CategoryRepository;
import com.example.backend.Search.dto.SearchRequest;
import com.example.backend.Search.dto.SearchResponse;
import com.example.backend.Search.dto.SearchResultItem;
import com.example.backend.Search.repository.VectorSearchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Orchestrates semantic product search.
 *
 * Flow:
 *  1. Embed user query via OpenAI
 *  2. Run cosine similarity search in pgvector
 *  3. Apply filters (price, category, stock)
 *  4. Sort by requested field
 *  5. Cache result in Redis (5 min)
 *  6. Return paginated SearchResponse
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SemanticSearchService {

    private final EmbeddingService embeddingService;
    private final VectorSearchRepository vectorSearchRepository;
    private final CategoryRepository categoryRepository;     // existing repo — for category name lookup

    @Value("${semantic.search.similarity-threshold:0.3}")
    private double similarityThreshold;

    // ── Main search ───────────────────────────────────────────────────────────

    @Cacheable(
            value   = "semantic-search",
            key     = "#req.query + '-' + #req.categoryId + '-' + #req.minPrice + '-' + #req.maxPrice + '-' + #req.page",
            unless  = "#result.totalResults == 0"
    )
    public SearchResponse search(SearchRequest req) {
        long start = System.currentTimeMillis();

        log.info("Semantic search: query='{}', category={}, price={}-{}, page={}",
                req.getQuery(), req.getCategoryId(), req.getMinPrice(), req.getMaxPrice(), req.getPage());

        // 1. Embed the query text
        float[] queryVector  = embeddingService.embed(req.getQuery());
        String  vectorString = toVectorString(queryVector);

        int offset = req.getPage() * req.getSize();
        String categoryIdStr = req.getCategoryId() != null ? req.getCategoryId().toString() : null;

        // 2. Run similarity search
        List<Object[]> rows = vectorSearchRepository.semanticSearch(
                vectorString,
                categoryIdStr,
                req.getMinPrice(),
                req.getMaxPrice(),
                Boolean.TRUE.equals(req.getInStockOnly()),
                similarityThreshold,
                req.getSize(),
                offset
        );

        // 3. Count total for pagination
        int total = vectorSearchRepository.countSemanticSearch(
                vectorString,
                categoryIdStr,
                req.getMinPrice(),
                req.getMaxPrice(),
                Boolean.TRUE.equals(req.getInStockOnly()),
                similarityThreshold
        );

        // 4. Map rows → DTOs
        List<SearchResultItem> items = mapRows(rows);

        // 5. Secondary sort if requested (RELEVANCE is default from pgvector)
        items = applySort(items, req.getSortBy());

        long elapsed = System.currentTimeMillis() - start;
        log.info("Search done in {}ms, {} total results", elapsed, total);

        return SearchResponse.builder()
                .results(items)
                .totalResults(total)
                .page(req.getPage())
                .size(req.getSize())
                .totalPages((int) Math.ceil((double) total / req.getSize()))
                .query(req.getQuery())
                .searchTimeMs(elapsed)
                .build();
    }

    // ── Similar products ──────────────────────────────────────────────────────

    @Cacheable(value = "similar-products", key = "#productId + '-' + #limit")
    public List<SearchResultItem> findSimilarProducts(UUID productId, int limit) {
        List<Object[]> rows = vectorSearchRepository.findSimilarProducts(productId.toString(), limit);
        return mapRows(rows);
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    /**
     * Map raw native-query Object[] rows to SearchResultItem DTOs.
     *
     * Column order (matches VectorSearchRepository SELECT):
     *   [0] id            UUID
     *   [1] name          String
     *   [2] description   String
     *   [3] price         BigDecimal
     *   [4] stock         Integer
     *   [5] image_url     String
     *   [6] active        Boolean
     *   [7] category_id   Long
     *   [8] seller_id     UUID
     *   [9] similarity    Double
     */
    private List<SearchResultItem> mapRows(List<Object[]> rows) {
        List<SearchResultItem> items = new ArrayList<>();

        for (Object[] row : rows) {
            try {
                Long catId = row[7] != null ? Long.valueOf(row[7].toString()) : null;

                // Fetch category name (cached in L1 JPA cache — cheap)
                String catName = null;
                if (catId != null) {
                    catName = categoryRepository.findById(catId)
                            .map(Category::getName)
                            .orElse(null);
                }

                items.add(SearchResultItem.builder()
                        .id(UUID.fromString(row[0].toString()))
                        .name((String) row[1])
                        .description((String) row[2])
                        .price(toBigDecimal(row[3]))
                        .stock(toInt(row[4]))
                        .imageUrl((String) row[5])
                        .active(row[6] != null && (Boolean) row[6])
                        .categoryId(catId)
                        .categoryName(catName)
                        .similarityScore(toDouble(row[9]))
                        .build());

            } catch (Exception e) {
                log.warn("Skipping malformed search result row: {}", e.getMessage());
            }
        }
        return items;
    }

    private List<SearchResultItem> applySort(List<SearchResultItem> items, SearchRequest.SortOption sort) {
        if (sort == null || sort == SearchRequest.SortOption.RELEVANCE) return items;

        return switch (sort) {
            case PRICE_ASC  -> items.stream()
                    .sorted(Comparator.comparing(SearchResultItem::getPrice))
                    .toList();
            case PRICE_DESC -> items.stream()
                    .sorted(Comparator.comparing(SearchResultItem::getPrice).reversed())
                    .toList();
            case RATING     -> items;   // rating not in product entity — extend later
            default         -> items;
        };
    }

    private String toVectorString(float[] v) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < v.length; i++) {
            sb.append(v[i]);
            if (i < v.length - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) return null;
        if (val instanceof BigDecimal bd) return bd;
        if (val instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return null;
    }

    private Integer toInt(Object val) {
        if (val == null) return null;
        if (val instanceof Integer i) return i;
        if (val instanceof Number n) return n.intValue();
        return null;
    }

    private double toDouble(Object val) {
        if (val == null) return 0.0;
        if (val instanceof Double d) return d;
        if (val instanceof Number n) return n.doubleValue();
        return 0.0;
    }
}