// FILE: src/main/java/com/example/backend/Search/service/EmbeddingService.java

package com.example.backend.Search.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

/**
 * Calls OpenAI Embeddings API to convert text → float[1536] vector.
 *
 * Shared by:
 *   - ProductIndexingService  (product create/update)
 *   - SemanticSearchService   (user query at search time)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingService {

    private final WebClient.Builder webClientBuilder;

    @Value("${openai.api.key}")
    private String openAiApiKey;

    @Value("${openai.api.embedding-url:https://api.openai.com/v1/embeddings}")
    private String embeddingUrl;

    @Value("${openai.api.embedding-model:text-embedding-3-small}")
    private String embeddingModel;

    // ── Single text → vector ──────────────────────────────────────────────────

    public float[] embed(String text) {
        log.debug("Embedding text: {}...", text.substring(0, Math.min(text.length(), 60)));

        EmbeddingApiResponse response = callApi(List.of(text));
        validateResponse(response);

        return toFloatArray(response.getData().get(0).getEmbedding());
    }

    // ── Batch texts → vectors (cheaper: one API call for many products) ───────

    public List<float[]> embedBatch(List<String> texts) {
        log.info("Batch embedding {} texts", texts.size());

        EmbeddingApiResponse response = callApi(texts);
        validateResponse(response);

        return response.getData().stream()
                .sorted((a, b) -> Integer.compare(a.getIndex(), b.getIndex()))
                .map(item -> toFloatArray(item.getEmbedding()))
                .toList();
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private EmbeddingApiResponse callApi(List<String> texts) {
        return webClientBuilder.build()
                .post()
                .uri(embeddingUrl)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + openAiApiKey)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .bodyValue(Map.of("model", embeddingModel, "input", texts))
                .retrieve()
                .onStatus(
                        status -> status.is4xxClientError() || status.is5xxServerError(),
                        resp -> resp.bodyToMono(String.class)
                                .map(body -> new EmbeddingException("OpenAI API error: " + body))
                )
                .bodyToMono(EmbeddingApiResponse.class)
                .block();
    }

    private void validateResponse(EmbeddingApiResponse response) {
        if (response == null || response.getData() == null || response.getData().isEmpty()) {
            throw new EmbeddingException("Empty response from OpenAI Embedding API");
        }
    }

    private float[] toFloatArray(List<Double> doubles) {
        float[] result = new float[doubles.size()];
        for (int i = 0; i < doubles.size(); i++) {
            result[i] = doubles.get(i).floatValue();
        }
        return result;
    }

    // ── Inner classes (OpenAI response shape) ────────────────────────────────

    @lombok.Data
    private static class EmbeddingApiResponse {
        private List<EmbeddingDataItem> data;
        private String model;
    }

    @lombok.Data
    private static class EmbeddingDataItem {
        private int index;
        private List<Double> embedding;
    }

    public static class EmbeddingException extends RuntimeException {
        public EmbeddingException(String message) { super(message); }
    }
}