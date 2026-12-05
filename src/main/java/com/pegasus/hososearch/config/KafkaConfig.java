package com.pegasus.hososearch.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaConfig.class);

    /**
     * Cấu hình xử lý lỗi cho Kafka Consumer (không tự động tạo topic vì topic đã có sẵn trên cluster).
     * Bỏ qua nhanh các bản tin poison-pill để tránh làm nghẽn consumer partition.
     */
    @Bean
    public CommonErrorHandler kafkaCommonErrorHandler() {
        return new DefaultErrorHandler(
                (record, exception) -> log.error(
                        "Skipped failed Kafka record from topic={}, partition={}, offset={}: {}",
                        record.topic(),
                        record.partition(),
                        record.offset(),
                        exception.getMessage(),
                        exception),
                new FixedBackOff(0L, 0L));
    }
}
