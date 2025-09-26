package com.example.testcaller.sender;

import static org.hamcrest.MatcherAssert.assertThat;

import com.example.testcaller.sender.domain.command.Auth;
import com.example.testcaller.sender.domain.command.Auth.Bearer;
import com.example.testcaller.sender.domain.command.Auth.None;
import com.example.testcaller.sender.domain.command.Body;
import com.example.testcaller.sender.domain.command.Body.Json;
import com.example.testcaller.sender.domain.command.Endpoint;
import com.example.testcaller.sender.domain.command.Headers;
import com.example.testcaller.sender.domain.command.HttpMethod;
import com.example.testcaller.sender.domain.command.QueryParams;
import com.example.testcaller.sender.domain.command.TestCallCommand;
import com.example.testcaller.sender.domain.command.TransportOptions;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.TemporalUnit;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import reactor.core.Disposable;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;
import reactor.util.retry.Retry;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SenderTest {

    private final Logger logger = LoggerFactory.getLogger(SenderTest.class);
    @Autowired
    Sender sender;
    @Autowired
    ObjectMapper om;
    @Test
    public void sendTest(){
        String base = "http://localhost:7080";
        String path = "/api/sitly/auth/login";
        String path2 = "/api/sitly/users/me";

        HttpMethod httpMethod = HttpMethod.POST;
        Endpoint endpoint = new Endpoint(base, path, Map.of());
        QueryParams params = QueryParams.of();
        Headers headers = Headers.jsonDefaults();
        Auth auth = null;
        Body body = new Json(Map.of("username", "user01", "password", "p@ssw0rd"));
        TransportOptions transportOptions = TransportOptions.defaults();

        TestCallCommand command = new TestCallCommand(httpMethod, endpoint, params, headers, auth,
            body, transportOptions);
        Mono<Dto> dtoMono = sender.send(command)
            .doOnSubscribe(sub -> logger.info("subscribed"))
            .doOnNext(v -> logger.info("after fetch: {}", v))
            .flatMap(res -> this.toDto(res, command))
            .timeout(Duration.ofMillis(command.transport().connectTimeoutMills()))
            .retryWhen(retriableBackoff())
            .publishOn(Schedulers.boundedElastic())
            ;

        StepVerifier.create(dtoMono)
            .assertNext(s -> {
                logger.info("web client call {}", s.toString());
            })
            .verifyComplete();

        Disposable send = sender.send(command)

            .publishOn(Schedulers.boundedElastic())
            .doOnNext(r -> {
                Object boddy = r.getBody();
                Map<String, String> boddy1 = (Map<String, String>) boddy;
                String s = boddy1.get("token");

                sender.send(new TestCallCommand(httpMethod, new Endpoint(base, path2, Map.of()), params, headers, new Bearer(s),
                    body, transportOptions))
                    .log("web client call "+path2, Level.INFO)
                        .subscribe();
            })
            .log("web client call", Level.INFO)
            .subscribe();

    }

    private Mono<Dto> toDto(ResponseEntity<Object> res, TestCallCommand command) {
        HttpStatus status = (HttpStatus) res.getStatusCode();
        if (status.is2xxSuccessful()) {
            return coerceToJsonNode(res.getBody())
                .map(node -> om.convertValue(node, Dto.class));
        }
        // 에러면 에러 바디도 읽어서 도메인 예외로 래핑
        return coerceToString(res.getBody())
            .defaultIfEmpty("")
            .flatMap(body -> Mono.error( ExternalCallException.fromResponse(res, command.buildUri(), command.method())));
    }
    // Object(body) -> JsonNode
    private Mono<JsonNode> coerceToJsonNode(Object body) {
        if (body == null) return Mono.empty();
        if (body instanceof JsonNode node) return Mono.just(node);
        if (body instanceof Map<?, ?> map) return Mono.fromCallable(() -> om.valueToTree(map));
        if (body instanceof String s)     return Mono.fromCallable(() -> om.readTree(s));
        if (body instanceof byte[] b)     return Mono.fromCallable(() -> om.readTree(b));
        return Mono.fromCallable(() -> om.valueToTree(body)); // 마지막 발악
    }
    // Object(body) -> String (로깅/예외용)
    private Mono<String> coerceToString(Object body) {
        if (body == null) return Mono.just("");
        if (body instanceof String s) return Mono.just(s);
        if (body instanceof byte[] b) return Mono.just(new String(b, StandardCharsets.UTF_8));
        return Mono.fromCallable(() -> om.writeValueAsString(body));
    }

    public record Dto(String token){}


    /**
     * 외부 HTTP 호출 실패를 도메인 친화적으로 감싸는 예외.
     * - 상태코드/헤더/바디/요청 메타(URI, Method, 발생시각)를 보존한다.
     * - 메시지는 짧고, toString은 바디를 안전하게 축약해 노출한다.
     */
    public static class ExternalCallException extends RuntimeException {

        private final HttpStatusCode status;
        private final HttpHeaders headers;
        private final String body;            // 텍스트 바디. 이진이면 Base64 등으로 변환해 넣어라.
        private final URI requestUri;
        private final HttpMethod method;
        private final Instant occurredAt;

        public ExternalCallException(
            HttpStatusCode status,
            HttpHeaders headers,
            String body,
            URI requestUri,
            HttpMethod method
        ) {
            super(buildMessage(status, requestUri, method));
            this.status = Objects.requireNonNull(status, "status");
            this.headers = headers != null ? HttpHeaders.readOnlyHttpHeaders(new HttpHeaders(headers)) : HttpHeaders.EMPTY;
            this.body = body;
            this.requestUri = Objects.requireNonNull(requestUri, "requestUri");
            this.method = Objects.requireNonNull(method, "method");
            this.occurredAt = Instant.now();
        }

        public ExternalCallException(
            HttpStatusCode status,
            HttpHeaders headers,
            String body,
            URI requestUri,
            HttpMethod method,
            Throwable cause
        ) {
            super(buildMessage(status, requestUri, method), cause);
            this.status = Objects.requireNonNull(status, "status");
            this.headers = headers != null ? HttpHeaders.readOnlyHttpHeaders(new HttpHeaders(headers)) : HttpHeaders.EMPTY;
            this.body = body;
            this.requestUri = Objects.requireNonNull(requestUri, "requestUri");
            this.method = Objects.requireNonNull(method, "method");
            this.occurredAt = Instant.now();
        }

        private static String buildMessage(HttpStatusCode status, URI uri, HttpMethod method) {
            return "External call failed: " + method + " " + uri + " -> " + status.value();
        }

        public HttpStatusCode getStatus() {
            return status;
        }

        public HttpHeaders getHeaders() {
            return headers;
        }

        public String getBody() {
            return body;
        }

        public URI getRequestUri() {
            return requestUri;
        }

        public HttpMethod getMethod() {
            return method;
        }

        public Instant getOccurredAt() {
            return occurredAt;
        }

        /** 헤더 first 값 편의 메서드 */
        public String getHeaderFirst(String name) {
            List<String> values = headers.get(name);
            return (values == null || values.isEmpty()) ? null : values.get(0);
        }

        /** 재시도 가치가 있는가? 5xx, 408, 429만 true. 필요하면 프로젝트 정책에 맞게 바꿔라. */
        public boolean isRetriable() {
            int code = status.value();
            return (code >= 500 && code < 600) || code == 408 || code == 429;
        }

        /** 위험한 바디는 축약해 보여주는 toString */
        @Override
        public String toString() {
            String bodyPreview = preview(body, 512);
            return "ExternalCallException{" +
                "status=" + status.value() +
                ", method=" + method +
                ", requestUri=" + requestUri +
                ", occurredAt=" + occurredAt +
                ", headers=" + safeHeaders(headers) +
                ", bodyPreview=" + bodyPreview +
                '}';
        }

        private static String preview(String s, int max) {
            if (s == null) return "<null>";
            if (s.length() <= max) return s;
            return s.substring(0, max) + "...(truncated)";
        }

        private static HttpHeaders safeHeaders(HttpHeaders src) {
            // Authorization 같은 민감 헤더를 가리고 싶으면 여기서 마스킹해라.
            HttpHeaders copy = new HttpHeaders();
            copy.putAll(src);
            List<String> auth = copy.remove(HttpHeaders.AUTHORIZATION);
            if (auth != null && !auth.isEmpty()) {
                copy.put(HttpHeaders.AUTHORIZATION, Collections.singletonList("***"));
            }
            return copy;
        }

        /* ---------- 팩토리/도우미 ---------- */

        /**
         * ResponseEntity와 요청 메타로 예외 생성.
         * 바디가 byte[]면 UTF-8로 변환을 시도한다. 필요 시 별도 처리해서 문자열로 넘겨라.
         */
        public static ExternalCallException fromResponse(
            ResponseEntity<?> res,
            URI requestUri,
            HttpMethod method
        ) {
            String bodyStr = null;
            Object body = res.getBody();
            if (body instanceof String s) {
                bodyStr = s;
            } else if (body instanceof byte[] b) {
                bodyStr = new String(b, StandardCharsets.UTF_8);
            } else if (body != null) {
                bodyStr = String.valueOf(body);
            }
            return new ExternalCallException(res.getStatusCode(), res.getHeaders(), bodyStr, requestUri, method);
        }


    }

    private Retry retriableBackoff() {
        return Retry.backoff(3, Duration.ofMillis(300))
            .filter(ex -> ex instanceof ExternalCallException e && e.isRetriable())
            .onRetryExhaustedThrow((spec, sig) -> sig.failure());
    }


}