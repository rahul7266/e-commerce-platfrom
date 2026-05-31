// FILE: src/main/java/com/example/backend/Search/Controller/SearchController.java
//
// Note: Controller is in "Controller/" (capital C) — matching your project convention
// e.g. Order/Controller/OrderController.java

package com.example.backend.Search.controller;

import com.example.backend.Search.dto.SearchRequest;
import com.example.backend.Search.dto.SearchResponse;
import com.example.backend.Search.dto.SearchResultItem;
import com.example.backend.Search.service.ProductIndexingService;
import com.example.backend.Search.service.SemanticSearchService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * SearchController
 *
 * Base URL: /api/v1/search
 *
 * Public endpoints:
 *   GET  /api/v1/search/ai                   — semantic search (query params)
 *   POST /api/v1/search/ai                   — semantic search (request body)
 *   GET  /api/v1/search/ai/similar/{id}      — similar products
 *
 * Admin endpoints:
 *   POST /api/v1/search/admin/reindex        — rebuild all embeddings
 *   POST /api/v1/search/admin/reindex/{id}   — reindex single product
 *   POST /api/v1/search/admin/reindex/missing — index unindexed only
 */
@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
public class SearchController {

    private final SemanticSearchService semanticSearchService;
    private final ProductIndexingService productIndexingService;

    // ── Public: GET search ────────────────────────────────────────────────────

    /**
     * GET /api/v1/search/ai?q=warm jacket for winter&maxPrice=1000&categoryId=...
     *
     * All filters are optional. Only q is required.
     */
    @GetMapping("/ai")
    public ResponseEntity<SearchResponse> search(
            @RequestParam                                              String           q,
            @RequestParam(required = false)                            UUID             categoryId,
            @RequestParam(required = false)                            BigDecimal       minPrice,
            @RequestParam(required = false)                            BigDecimal       maxPrice,
            @RequestParam(required = false, defaultValue = "true")     boolean          inStockOnly,
            @RequestParam(required = false, defaultValue = "RELEVANCE") SearchRequest.SortOption sortBy,
            @RequestParam(defaultValue = "0")  @Min(0)                 int              page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50)        int              size
    ) {
        SearchRequest req = SearchRequest.builder()
                .query(q)
                .categoryId(categoryId)
                .minPrice(minPrice)
                .maxPrice(maxPrice)
                .inStockOnly(inStockOnly)
                .sortBy(sortBy)
                .page(page)
                .size(size)
                .build();

        return ResponseEntity.ok(semanticSearchService.search(req));
    }

    // ── Public: POST search ───────────────────────────────────────────────────

    /**
     * POST /api/v1/search/ai
     * Body: { "query": "gaming headset", "maxPrice": 5000, "categoryId": "..." }
     *
     * Use this when you need complex filters from the frontend.
     */
    @PostMapping("/ai")
    public ResponseEntity<SearchResponse> searchPost(
            @Valid @RequestBody SearchRequest req
    ) {
        return ResponseEntity.ok(semanticSearchService.search(req));
    }

    // ── Public: Similar products ──────────────────────────────────────────────

    /**
     * GET /api/v1/search/ai/similar/{productId}?limit=6
     *
     * Returns products most similar to the given product.
     * Use on product detail page for "You may also like" section.
     */
    @GetMapping("/ai/similar/{productId}")
    public ResponseEntity<List<SearchResultItem>> similarProducts(
            @PathVariable                              UUID productId,
            @RequestParam(defaultValue = "6") @Max(20) int  limit
    ) {
        return ResponseEntity.ok(semanticSearchService.findSimilarProducts(productId, limit));
    }

    // ── Admin: reindex all ────────────────────────────────────────────────────

    /**
     * POST /api/v1/search/admin/reindex
     *
     * Triggers async re-embedding of ALL active products.
     * Use when setting up pgvector for the first time or switching models.
     * Returns immediately — job runs in background.
     */
    @PostMapping("/admin/reindex")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ResponseEntity<Map<String, String>> reindexAll() {
        productIndexingService.indexAllProducts();
        return ResponseEntity.accepted().body(Map.of(
                "status",  "started",
                "message", "Full re-index started in background. Check application logs for progress."
        ));
    }

    /**
     * POST /api/v1/search/admin/reindex/missing
     *
     * Indexes only products that have no embedding yet.
     * Lighter than reindexAll — safe to run anytime.
     */
    @PostMapping("/admin/reindex/missing")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ResponseEntity<Map<String, String>> reindexMissing() {
        productIndexingService.indexMissingProducts();
        return ResponseEntity.accepted().body(Map.of(
                "status",  "started",
                "message", "Indexing missing products started in background."
        ));
    }
}