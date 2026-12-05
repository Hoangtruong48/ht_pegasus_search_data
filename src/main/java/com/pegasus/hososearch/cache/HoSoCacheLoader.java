package com.pegasus.hososearch.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.AsyncCacheLoader;
import com.pegasus.hososearch.repository.HoSoRepository;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.zip.GZIPOutputStream;
import org.bson.Document;
import org.springframework.stereotype.Component;
import reactor.core.scheduler.Schedulers;

@Component
public class HoSoCacheLoader implements AsyncCacheLoader<String, byte[]> {

    private static final int INITIAL_BUFFER_SIZE = 1024;

    private final HoSoRepository hoSoRepository;
    private final ObjectMapper objectMapper;

    public HoSoCacheLoader(HoSoRepository hoSoRepository, ObjectMapper objectMapper) {
        this.hoSoRepository = hoSoRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Khi Cache Miss:
     * 1. Query MongoDB reactive theo _id (có hard timeout 50ms).
     * 2. Chuyển sang boundedElastic scheduler để serialize JSON + nén GZIP thành byte[],
     *    tuyệt đối không chặn Netty Event Loop.
     * 3. Nếu không tìm thấy (Mono.empty()), toFuture() trả về CompletableFuture hoàn thành với null;
     *    Caffeine tự động KHÔNG lưu giá trị null hay ngoại lệ vào cache.
     */
    @Override
    public CompletableFuture<byte[]> asyncLoad(String key, Executor executor) {
        return hoSoRepository.findRawById(key)
                .publishOn(Schedulers.boundedElastic())
                .map(this::serializeAndCompress)
                .toFuture();
    }

    public byte[] serializeAndCompress(Document document) {
        ByteArrayOutputStream byteStream = new ByteArrayOutputStream(INITIAL_BUFFER_SIZE);
        try (GZIPOutputStream gzipStream = new GZIPOutputStream(byteStream)) {
            objectMapper.writeValue(gzipStream, document);
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to serialize and GZIP compress HoSo document", ex);
        }
        return byteStream.toByteArray();
    }
}
