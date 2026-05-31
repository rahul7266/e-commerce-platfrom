package com.example.backend.Config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executor;

@Slf4j
@Configuration
@EnableCaching
@EnableAsync
@EnableScheduling
public class SearchConfig {

    // pgvectorInit bean removed —
    // @JdbcTypeCode(SqlTypes.VECTOR) on Product entity handles
    // the type mapping automatically via Hibernate 6.
    // No manual JDBC type registration needed.

    // ── 1. WebClient (for OpenAI Embedding API calls) ─────────────────────────

    @Bean
    public WebClient.Builder webClientBuilder() {
        return WebClient.builder()
                .codecs(config -> config
                        .defaultCodecs()
                        .maxInMemorySize(10 * 1024 * 1024));  // 10 MB
    }

    // ── 2. Redis Cache Manager ────────────────────────────────────────────────
    //
    // Cache names:
    //   "semantic-search"  — search results,   TTL 5 min
    //   "similar-products" — similar products,  TTL 1 hour

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory cf) {
        RedisCacheConfiguration base = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(5))
                .serializeValuesWith(
                        RedisSerializationContext.SerializationPair.fromSerializer(
                                RedisSerializer.json()
                        )
                )
                .disableCachingNullValues();

        Map<String, RedisCacheConfiguration> configs = new HashMap<>();
        configs.put("semantic-search",  base.entryTtl(Duration.ofMinutes(5)));
        configs.put("similar-products", base.entryTtl(Duration.ofHours(1)));

        return RedisCacheManager.builder(cf)
                .cacheDefaults(base)
                .withInitialCacheConfigurations(configs)
                .build();
    }

    // ── 3. Dedicated thread pool for @Async embedding tasks ───────────────────
    //
    // Keeps background indexing on its own threads so it never blocks
    // your web request threads.

    @Bean(name = "indexingTaskExecutor")
    public Executor indexingTaskExecutor() {
        ThreadPoolTaskExecutor ex = new ThreadPoolTaskExecutor();
        ex.setCorePoolSize(2);
        ex.setMaxPoolSize(5);
        ex.setQueueCapacity(100);
        ex.setThreadNamePrefix("indexing-");
        ex.setWaitForTasksToCompleteOnShutdown(true);
        ex.setAwaitTerminationSeconds(30);
        ex.initialize();
        return ex;
    }
}