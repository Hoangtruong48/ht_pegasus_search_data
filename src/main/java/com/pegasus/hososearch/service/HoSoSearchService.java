package com.pegasus.hososearch.service;

import com.github.benmanes.caffeine.cache.AsyncLoadingCache;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class HoSoSearchService {

    private final AsyncLoadingCache<String, byte[]> hoSoCache;

    public HoSoSearchService(AsyncLoadingCache<String, byte[]> hoSoCache) {
        this.hoSoCache = hoSoCache;
    }

    /**
     * Đọc payload JSON đã nén GZIP từ AsyncLoadingCache.
     * - Cache Hit: Hoàn thành ngay lập tức mà không block Netty Event Loop.
     * - Cache Miss: Tự động gộp các request trùng id vào cùng một CompletableFuture<byte[]>.
     * - Không tìm thấy trong DB: CompletableFuture hoàn thành với null -> Mono.empty() (không cache).
     */
    public Mono<byte[]> getCompressedHoSoById(String id) {
        return Mono.fromFuture(() -> hoSoCache.get(id));
    }
}
