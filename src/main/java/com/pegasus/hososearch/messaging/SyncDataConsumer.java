package com.pegasus.hososearch.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.AsyncLoadingCache;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class SyncDataConsumer {

    private static final Logger log = LoggerFactory.getLogger(SyncDataConsumer.class);

    private final AsyncLoadingCache<String, byte[]> hoSoCache;
    private final ObjectMapper objectMapper;

    public SyncDataConsumer(AsyncLoadingCache<String, byte[]> hoSoCache, ObjectMapper objectMapper) {
        this.hoSoCache = hoSoCache;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${app.kafka.sync-topic}")
    public void onSyncDataMessage(String payload) {
        if (payload == null || payload.isBlank()) {
            log.warn("Ignored blank message on sync_data topic");
            return;
        }

        final SyncDataEvent event;
        try {
            event = objectMapper.readValue(payload, SyncDataEvent.class);
        } catch (JsonProcessingException ex) {
            log.warn("Failed to parse sync_data JSON payload '{}': {}", payload, ex.getMessage());
            return;
        }

        if (!event.hasValidHoSoId()) {
            log.warn("Ignored sync_data event without valid hoSoId: {}", payload);
            return;
        }

        if (event.isInvalidationAction()) {
            hoSoCache.synchronous().invalidate(event.hoSoId());
            log.debug("Invalidated cache for hoSoId={} due to action={}", event.hoSoId(), event.action());
        } else {
            log.debug("Ignored unsupported action={} for hoSoId={}", event.action(), event.hoSoId());
        }
    }
}
