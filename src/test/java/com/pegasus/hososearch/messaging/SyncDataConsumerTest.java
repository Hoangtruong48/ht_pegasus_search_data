package com.pegasus.hososearch.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.AsyncLoadingCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SyncDataConsumerTest {

    private AsyncLoadingCache<String, byte[]> hoSoCache;
    private SyncDataConsumer syncDataConsumer;

    @BeforeEach
    void setUp() {
        this.hoSoCache = Caffeine.newBuilder()
                .recordStats()
                .buildAsync((key, executor) ->
                        CompletableFuture.completedFuture(key.getBytes(StandardCharsets.UTF_8)));

        this.syncDataConsumer = new SyncDataConsumer(hoSoCache, new ObjectMapper());
    }

    @Test
    void shouldInvalidateCacheEntryOnUpdateEvent() {
        hoSoCache.get("HS-001").join();
        hoSoCache.get("HS-KEEP").join();
        assertThat(hoSoCache.synchronous().getIfPresent("HS-001")).isNotNull();

        syncDataConsumer.onSyncDataMessage("{\"hoSoId\": \"HS-001\", \"action\": \"UPDATE\"}");

        assertThat(hoSoCache.synchronous().getIfPresent("HS-001")).isNull();
        assertThat(hoSoCache.synchronous().getIfPresent("HS-KEEP")).isNotNull();
    }

    @Test
    void shouldInvalidateCacheEntryOnDeleteEventWithExtraFields() {
        hoSoCache.get("HS-002").join();
        assertThat(hoSoCache.synchronous().getIfPresent("HS-002")).isNotNull();

        syncDataConsumer.onSyncDataMessage(
                "{\"hoSoId\": \"HS-002\", \"action\": \"DELETE\", \"updatedAt\": \"2026-12-05T15:00:00Z\"}");

        assertThat(hoSoCache.synchronous().getIfPresent("HS-002")).isNull();
    }

    @Test
    void shouldIgnoreMalformedJsonAndUnsupportedActionSafely() {
        hoSoCache.get("HS-003").join();

        syncDataConsumer.onSyncDataMessage("{invalid-json");
        syncDataConsumer.onSyncDataMessage("{\"hoSoId\": \"HS-003\", \"action\": \"NOOP\"}");
        syncDataConsumer.onSyncDataMessage("{\"hoSoId\": \"\", \"action\": \"UPDATE\"}");

        assertThat(hoSoCache.synchronous().getIfPresent("HS-003")).isNotNull();
    }
}
