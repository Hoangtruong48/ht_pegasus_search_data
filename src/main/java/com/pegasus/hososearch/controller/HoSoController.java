package com.pegasus.hososearch.controller;

import com.pegasus.hososearch.service.HoSoSearchService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/ho-so")
public class HoSoController {

    private static final String GZIP_ENCODING = "gzip";
    private static final ResponseEntity<byte[]> NOT_FOUND_RESPONSE = ResponseEntity.notFound().build();

    private final HoSoSearchService hoSoSearchService;

    public HoSoController(HoSoSearchService hoSoSearchService) {
        this.hoSoSearchService = hoSoSearchService;
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<byte[]>> getHoSoById(@PathVariable String id) {
        return hoSoSearchService.getCompressedHoSoById(id)
                .map(compressedBytes -> ResponseEntity.ok()
                        .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .header(HttpHeaders.CONTENT_ENCODING, GZIP_ENCODING)
                        .contentLength(compressedBytes.length)
                        .body(compressedBytes))
                .defaultIfEmpty(NOT_FOUND_RESPONSE);
    }
}
