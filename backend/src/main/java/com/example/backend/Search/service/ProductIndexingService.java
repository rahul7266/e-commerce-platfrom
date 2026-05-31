// FILE: src/main/java/com/example/backend/Search/service/ProductIndexingService.java

package com.example.backend.Search.service;

import com.example.backend.Product.entity.Product;
import com.example.backend.Search.repository.VectorSearchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Handles generating and storing embeddings for products.
 *
 * Entry points:
 *   indexProduct()      — called from ProductService on create/update  (@Async)
 *   indexAllProducts()  — admin "reindex everything"                   (@Async)
 *   scheduledReindex()  — nightly cron safety net
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductIndexingService {

    private final EmbeddingService embeddingService;
    private final VectorSearchRepository vectorSearchRepository;

    @Value("${semantic.search.embedding-batch-size:50}")
    private int batchSize;

    // ── Called from ProductService after save ─────────────────────────────────

    /**
     * Generate and persist embedding for a single product.
     *
     * @Async — fires in background thread so it doesn't slow down
     * the product create/update API response.
     *
     * HOW TO CALL FROM ProductService:
     *   productIndexingService.indexProduct(savedProduct);
     */
    @Async("indexingTaskExecutor")
    public void indexProduct(Product product) {
        try {
            log.info("Indexing product id={} name={}", product.getId(), product.getName());

            float[] vector = embeddingService.embed(product.toEmbeddingText());

            vectorSearchRepository.updateProductEmbedding(
                    product.getId().toString(),
                    toVectorString(vector)
            );

            log.info("Indexed product id={}", product.getId());

        } catch (Exception e) {
            // Don't fail product create if embedding fails — just log
            log.error("Failed to index product id={}: {}", product.getId(), e.getMessage(), e);
        }
    }

    // ── Admin: reindex everything ──────────────────────────────────────────────

    @Async("indexingTaskExecutor")
    public void indexAllProducts() {
        log.info("Starting full product re-index...");

        List<Product> all = vectorSearchRepository.findAll().stream()
                .filter(product -> Boolean.TRUE.equals(product.getActive()))
                .toList();

        log.info("{} active products to index", all.size());
        processBatches(all);
        log.info("Full re-index complete");
    }

    @Async("indexingTaskExecutor")
    public void indexMissingProducts() {
        List<Product> unindexed = vectorSearchRepository.findProductsWithoutEmbedding();

        if (unindexed.isEmpty()) {
            log.info("All products already indexed");
            return;
        }

        log.info("{} unindexed products found", unindexed.size());
        processBatches(unindexed);
    }

    // ── Nightly safety net ────────────────────────────────────────────────────

    @Scheduled(cron = "0 0 2 * * *")       // every night at 2:00 AM
    public void scheduledReindex() {
        log.info("Nightly re-index check running...");
        indexMissingProducts();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void processBatches(List<Product> products) {
        for (int i = 0; i < products.size(); i += batchSize) {
            int end = Math.min(i + batchSize, products.size());
            List<Product> batch = products.subList(i, end);

            try {
                List<String> texts = batch.stream()
                        .map(Product::toEmbeddingText)
                        .toList();

                List<float[]> vectors = embeddingService.embedBatch(texts);

                for (int j = 0; j < batch.size(); j++) {
                    vectorSearchRepository.updateProductEmbedding(
                            batch.get(j).getId().toString(),
                            toVectorString(vectors.get(j))
                    );
                }

                log.info("Indexed batch {}-{}", i, end);
                Thread.sleep(200);   // rate-limit buffer

            } catch (Exception e) {
                log.error("Batch indexing failed for {}-{}: {}", i, end, e.getMessage());
            }
        }
    }

    /** Convert float[] → "[0.1,0.2,...]" string accepted by pgvector CAST */
    private String toVectorString(float[] v) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < v.length; i++) {
            sb.append(v[i]);
            if (i < v.length - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }
}