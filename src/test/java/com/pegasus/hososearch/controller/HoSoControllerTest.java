package com.pegasus.hososearch.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.pegasus.hososearch.service.HoSoSearchService;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeoutException;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

@ExtendWith(MockitoExtension.class)
class HoSoControllerTest {

    @Mock
    private HoSoSearchService hoSoSearchService;

    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        HoSoController controller = new HoSoController(hoSoSearchService);
        this.webTestClient = WebTestClient.bindToController(controller)
                .controllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldReturn200WithJsonContentTypeAndGzipEncodingOnHit() throws IOException {
        String rawJson = "{\"_id\":\"HS-100\",\"maHoSo\":\"000.00.01.H01\",\"trangThai\":\"DA_TRA_KET_QUA\"}";
        byte[] gzipPayload = gzip(rawJson);

        when(hoSoSearchService.getCompressedHoSoById("HS-100"))
                .thenReturn(Mono.just(gzipPayload));

        byte[] responseBody = webTestClient.get()
                .uri("/api/v1/ho-so/HS-100")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .expectHeader().valueEquals(HttpHeaders.CONTENT_ENCODING, "gzip")
                .expectHeader().contentLength(gzipPayload.length)
                .expectBody(byte[].class)
                .returnResult()
                .getResponseBody();

        assertThat(responseBody).isNotNull();
        assertThat(gunzip(responseBody)).isEqualTo(rawJson);
    }

    @Test
    void shouldReturn404WithoutGzipHeaderWhenHoSoNotFound() {
        when(hoSoSearchService.getCompressedHoSoById("HS-MISSING"))
                .thenReturn(Mono.empty());

        webTestClient.get()
                .uri("/api/v1/ho-so/HS-MISSING")
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().doesNotExist(HttpHeaders.CONTENT_ENCODING);
    }

    @Test
    void shouldReturn504GatewayTimeoutWhenMongoQueryExceeds50ms() {
        when(hoSoSearchService.getCompressedHoSoById("HS-TIMEOUT"))
                .thenReturn(Mono.error(new TimeoutException("Did not observe any item within 50ms")));

        webTestClient.get()
                .uri("/api/v1/ho-so/HS-TIMEOUT")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.GATEWAY_TIMEOUT)
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectHeader().doesNotExist(HttpHeaders.CONTENT_ENCODING)
                .expectBody()
                .jsonPath("$.status").isEqualTo(504);
    }

    private static byte[] gzip(String json) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPOutputStream gzipOut = new GZIPOutputStream(out)) {
            gzipOut.write(json.getBytes(StandardCharsets.UTF_8));
        }
        return out.toByteArray();
    }

    private static String gunzip(byte[] compressed) throws IOException {
        try (GZIPInputStream gzipIn = new GZIPInputStream(new ByteArrayInputStream(compressed))) {
            return new String(gzipIn.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
