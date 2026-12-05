package com.pegasus.hososearch.config;

import com.github.benmanes.caffeine.cache.AsyncLoadingCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.pegasus.hososearch.cache.HoSoCacheLoader;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.cache.CaffeineCacheMetrics;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CacheConfig {

    private static final long ENTRY_OVERHEAD_BYTES = 64L;

    @Bean
    public AsyncLoadingCache<String, byte[]> hoSoCache(
            AppProperties appProperties,
            HoSoCacheLoader hoSoCacheLoader,
            ObjectProvider<MeterRegistry> meterRegistryProvider) {

        long maxWeightBytes = appProperties.getCache().getMaxWeight().toBytes();

        AsyncLoadingCache<String, byte[]> cache = Caffeine.newBuilder()
                .maximumWeight(maxWeightBytes)
                .weigher(CacheConfig::calculateEntryWeight)
                .recordStats()
                .buildAsync(hoSoCacheLoader);

        meterRegistryProvider.ifAvailable(registry ->
                CaffeineCacheMetrics.monitor(registry, cache.synchronous(), "hoso.cache"));

        return cache;
    }

    public static int calculateEntryWeight(String key, byte[] value) {
        long estimatedBytes = (long) value.length + ((long) key.length() * 2L) + ENTRY_OVERHEAD_BYTES;
        return (int) Math.min(estimatedBytes, Integer.MAX_VALUE);
    }
}
