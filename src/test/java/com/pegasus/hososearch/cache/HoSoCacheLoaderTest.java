package com.pegasus.hososearch.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.AsyncLoadingCache;
import com.pegasus.hososearch.config.AppProperties;
import com.pegasus.hososearch.config.CacheConfig;
import com.pegasus.hososearch.config.JacksonConfig;
import com.pegasus.hososearch.repository.HoSoRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeoutException;
import java.util.zip.GZIPInputStream;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import reactor.core.publisher.Mono;

@ExtendWith(MockitoExtension.class)
class HoSoCacheLoaderTest {

    @Mock
    private ReactiveMongoTemplate reactiveMongoTemplate;

    private ObjectMapper objectMapper;
    private AsyncLoadingCache<String, byte[]> hoSoCache;

    @BeforeEach
    void setUp() {
        Jackson2ObjectMapperBuilder builder = new Jackson2ObjectMapperBuilder();
        new JacksonConfig().bsonJacksonCustomizer().customize(builder);
        this.objectMapper = builder.build();

        AppProperties appProperties = new AppProperties();
        appProperties.getMongodb().setCollection("ho_so");
        appProperties.getMongodb().setQueryTimeout(Duration.ofMillis(50));

        HoSoRepository repository = new HoSoRepository(reactiveMongoTemplate, appProperties);
        HoSoCacheLoader cacheLoader = new HoSoCacheLoader(repository, objectMapper);

        StaticListableBeanFactory beanFactory = new StaticListableBeanFactory();
        beanFactory.addBean("meterRegistry", new SimpleMeterRegistry());

        this.hoSoCache = new CacheConfig()
                .hoSoCache(appProperties, cacheLoader, beanFactory.getBeanProvider(io.micrometer.core.instrument.MeterRegistry.class));
    }

    @Test
    void shouldLoadCompressCacheAndServeSubsequentHitsFromMemory() throws Exception {
        ObjectId attachmentId = new ObjectId("65f1a2b3c4d5e6f7a8b9c0d1");
        Document doc = new Document("_id", "HS-001")
                .append("tenHoSo", "Cấp đổi hộ chiếu phổ thông")
                .append("lePhi", new Decimal128(new BigDecimal("200000.50")))
                .append("fileDinhKemId", attachmentId);

        when(reactiveMongoTemplate.findOne(any(Query.class), eq(Document.class), eq("ho_so")))
                .thenReturn(Mono.just(doc));

        byte[] firstResult = hoSoCache.get("HS-001").join();
        byte[] secondResult = hoSoCache.get("HS-001").join();

        assertThat(secondResult).isSameAs(firstResult);
        verify(reactiveMongoTemplate, times(1))
                .findOne(any(Query.class), eq(Document.class), eq("ho_so"));

        JsonNode json = decompressAndParse(firstResult);
        assertThat(json.get("_id").asText()).isEqualTo("HS-001");
        assertThat(json.get("tenHoSo").asText()).isEqualTo("Cấp đổi hộ chiếu phổ thông");
        assertThat(json.get("lePhi").decimalValue()).isEqualByComparingTo("200000.50");
        assertThat(json.get("fileDinhKemId").asText()).isEqualTo("65f1a2b3c4d5e6f7a8b9c0d1");

        assertThat(hoSoCache.synchronous().stats().missCount()).isEqualTo(1L);
        assertThat(hoSoCache.synchronous().stats().hitCount()).isEqualTo(1L);
    }

    @Test
    void shouldCoalesceConcurrentRequestsForSameId() {
        Document doc = new Document("_id", "HS-COALESCE").append("trangThai", "DANG_XU_LY");

        when(reactiveMongoTemplate.findOne(any(Query.class), eq(Document.class), eq("ho_so")))
                .thenReturn(Mono.just(doc).delayElement(Duration.ofMillis(15)));

        List<CompletableFuture<byte[]>> futures = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            futures.add(hoSoCache.get("HS-COALESCE"));
        }

        CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).join();

        byte[] expected = futures.get(0).join();
        assertThat(expected).isNotEmpty();
        for (CompletableFuture<byte[]> future : futures) {
            assertThat(future.join()).isSameAs(expected);
        }

        verify(reactiveMongoTemplate, times(1))
                .findOne(any(Query.class), eq(Document.class), eq("ho_so"));
    }

    @Test
    void shouldNotCacheWhenDocumentNotFoundInMongoDb() {
        when(reactiveMongoTemplate.findOne(any(Query.class), eq(Document.class), eq("ho_so")))
                .thenReturn(Mono.empty());

        byte[] result = hoSoCache.get("HS-NOT-FOUND").join();

        assertThat(result).isNull();
        assertThat(hoSoCache.synchronous().getIfPresent("HS-NOT-FOUND")).isNull();

        // Lần gọi tiếp theo vẫn phải truy vấn lại DB vì kết quả rỗng không được lưu vào cache
        byte[] secondResult = hoSoCache.get("HS-NOT-FOUND").join();
        assertThat(secondResult).isNull();
        verify(reactiveMongoTemplate, times(2))
                .findOne(any(Query.class), eq(Document.class), eq("ho_so"));
    }

    @Test
    void shouldEnforce50msHardTimeoutAndNotCacheFailure() {
        Document recoveredDoc = new Document("_id", "HS-SLOW").append("trangThai", "HOAN_THANH");

        when(reactiveMongoTemplate.findOne(any(Query.class), eq(Document.class), eq("ho_so")))
                .thenReturn(Mono.just(recoveredDoc).delayElement(Duration.ofMillis(200)))
                .thenReturn(Mono.just(recoveredDoc));

        assertThatThrownBy(() -> hoSoCache.get("HS-SLOW").join())
                .isInstanceOf(CompletionException.class)
                .hasCauseInstanceOf(TimeoutException.class);

        assertThat(hoSoCache.synchronous().getIfPresent("HS-SLOW")).isNull();

        // Khi DB hồi phục tốc độ, truy vấn lại phải thành công vì lỗi timeout trước đó không bị cache
        byte[] recoveredBytes = hoSoCache.get("HS-SLOW").join();
        assertThat(recoveredBytes).isNotEmpty();
    }

    private JsonNode decompressAndParse(byte[] compressed) throws IOException {
        try (GZIPInputStream gzipInputStream = new GZIPInputStream(new ByteArrayInputStream(compressed))) {
            return objectMapper.readTree(gzipInputStream);
        }
    }
}
