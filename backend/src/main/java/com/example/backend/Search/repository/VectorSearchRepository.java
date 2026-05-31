// FILE: src/main/java/com/example/backend/Search/repository/VectorSearchRepository.java

package com.example.backend.Search.repository;

import com.example.backend.Product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * pgvector similarity search queries.
 *
 * Key operator:  <=>  computes cosine distance (0 = identical, 2 = opposite)
 * Similarity  =  1 - cosine_distance  (1.0 = perfect match)
 *
 * We filter: (1 - (embedding <=> query)) >= :threshold
 */
@Repository
public interface VectorSearchRepository extends JpaRepository<Product, UUID> {

    // ── MAIN SEARCH ───────────────────────────────────────────────────────────

    /**
     * Semantic search with optional filters.
     * Returns raw Object[] rows — mapped to DTOs in SemanticSearchService.
     *
     * Column order:
     *   [0] id, [1] name, [2] description, [3] price,
     *   [4] stock, [5] image_url, [6] active,
     *   [7] category_id, [8] seller_id, [9] similarity_score
     */
    @Query(value = """
            SELECT p.id,
                   p.name,
                   p.description,
                   p.price,
                   p.stock,
                   p.image_url,
                   p.active,
                   p.category_id,
                   p.seller_id,
                   1 - (p.embedding <=> CAST(:embedding AS vector)) AS similarity_score
            FROM products p
            WHERE p.active = true
              AND (:inStockOnly = false OR p.stock > 0)
              AND (:categoryId IS NULL  OR p.category_id = CAST(:categoryId AS uuid))
              AND (:minPrice   IS NULL  OR p.price >= CAST(:minPrice AS numeric))
              AND (:maxPrice   IS NULL  OR p.price <= CAST(:maxPrice AS numeric))
              AND (1 - (p.embedding <=> CAST(:embedding AS vector))) >= :threshold
            ORDER BY p.embedding <=> CAST(:embedding AS vector)
            LIMIT :lim OFFSET :off
            """, nativeQuery = true)
    List<Object[]> semanticSearch(
            @Param("embedding")   String embedding,
            @Param("categoryId")  String categoryId,
            @Param("minPrice")    BigDecimal minPrice,
            @Param("maxPrice")    BigDecimal maxPrice,
            @Param("inStockOnly") boolean inStockOnly,
            @Param("threshold")   double threshold,
            @Param("lim")         int limit,
            @Param("off")         int offset
    );

    /**
     * Total count for pagination (same filters, no LIMIT/OFFSET).
     */
    @Query(value = """
            SELECT COUNT(*)
            FROM products p
            WHERE p.active = true
              AND (:inStockOnly = false OR p.stock > 0)
              AND (:categoryId IS NULL  OR p.category_id = CAST(:categoryId AS uuid))
              AND (:minPrice   IS NULL  OR p.price >= CAST(:minPrice AS numeric))
              AND (:maxPrice   IS NULL  OR p.price <= CAST(:maxPrice AS numeric))
              AND (1 - (p.embedding <=> CAST(:embedding AS vector))) >= :threshold
            """, nativeQuery = true)
    int countSemanticSearch(
            @Param("embedding")   String embedding,
            @Param("categoryId")  String categoryId,
            @Param("minPrice")    BigDecimal minPrice,
            @Param("maxPrice")    BigDecimal maxPrice,
            @Param("inStockOnly") boolean inStockOnly,
            @Param("threshold")   double threshold
    );

    // ── SIMILAR PRODUCTS (for "You may also like") ────────────────────────────

    @Query(value = """
            SELECT p.id,
                   p.name,
                   p.description,
                   p.price,
                   p.stock,
                   p.image_url,
                   p.active,
                   p.category_id,
                   p.seller_id,
                   1 - (p.embedding <=> (
                       SELECT embedding FROM products WHERE id = CAST(:productId AS uuid)
                   )) AS similarity_score
            FROM products p
            WHERE p.id != CAST(:productId AS uuid)
              AND p.active = true
              AND p.stock > 0
            ORDER BY p.embedding <=> (
                SELECT embedding FROM products WHERE id = CAST(:productId AS uuid)
            )
            LIMIT :lim
            """, nativeQuery = true)
    List<Object[]> findSimilarProducts(
            @Param("productId") String productId,
            @Param("lim")       int limit
    );

    // ── INDEXING HELPERS ──────────────────────────────────────────────────────

    @Modifying
    @Transactional
    @Query(value = """
            UPDATE products
            SET embedding  = CAST(:embedding AS vector),
                updated_at = NOW()
            WHERE id = CAST(:productId AS uuid)
            """, nativeQuery = true)
    void updateProductEmbedding(
            @Param("productId") String productId,
            @Param("embedding") String embedding
    );

    /** Products that don't have an embedding yet (used by nightly job). */
    @Query("SELECT p FROM Product p WHERE p.embedding IS NULL AND p.active = true")
    List<Product> findProductsWithoutEmbedding();
}