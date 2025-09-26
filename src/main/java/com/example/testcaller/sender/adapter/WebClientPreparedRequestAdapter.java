package com.example.testcaller.sender.adapter;

import com.example.testcaller.sender.domain.prepared.PreparedBody;
import com.example.testcaller.sender.domain.prepared.PreparedRequest;
import com.example.testcaller.sender.domain.command.Headers;
import com.example.testcaller.sender.domain.prepared.PreparedBody.Part;
import com.example.testcaller.sender.domain.command.HttpMethod;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

public final class WebClientPreparedRequestAdapter {
    private WebClientPreparedRequestAdapter() {}

    /** 이미 만든 RequestBodySpec에 PreparedRequest를 적용 */
    public static WebClient.RequestHeadersSpec<?> apply(WebClient.RequestBodySpec spec,
        PreparedRequest request) {
        if (request == null) return spec;

        // 1) Headers: 사용자 값 우선
        var map = request.headers().values();
        spec.headers(h -> map.forEach((k, vs) -> {
            if (k == null || vs == null) return;
            vs.forEach(v -> { if (v != null) h.add(k, v); });
        }));


        // 2) Content-Type: PreparedBody에 지정돼 있고, 사용자가 미지정인 경우만 세팅
        var body = request.body();
        boolean userSetContentType = containsHeaderIgnoreCase(request.headers());
        if (!userSetContentType) {
            spec.header(HttpHeaders.CONTENT_TYPE, body.contentType());
        }

        // 3) Body: KIND별로 매핑
        if (body.kind() == PreparedBody.Kind.NONE) {
            return spec;
        }

        return switch (body.kind()) {
            case RAW, JSON, BINARY -> spec.bodyValue(body.payload());

            case FORM -> {
                @SuppressWarnings("unchecked")
                Map<String, List<String>> formMap = (Map<String, List<String>>) body.payload();
                MultiValueMap<String, String> form = new LinkedMultiValueMap<>();

                formMap.forEach((k, vs) -> {
                    if (k == null || vs == null) return;
                    vs.forEach(v -> { if (v != null) form.add(k, v); });
                });

                yield spec.body(BodyInserters.fromFormData(form));
            }

            case MULTIPART -> {
                @SuppressWarnings("unchecked")
                List<PreparedBody.Part> parts = (List<Part>) body.payload();
                var mb = new MultipartBodyBuilder();
                if (parts != null) {
                    for (var p : parts) {
                        if (p == null) continue;
                        if (p.bytes() != null) {
                            var partSpec = mb.part(p.name(), p.bytes());
                            if (p.filename() != null) partSpec.filename(p.filename());
                            if (p.contentType() != null) partSpec.contentType(MediaType.parseMediaType(p.contentType()));
                        } else {
                            var partSpec = mb.part(p.name(), p.text() == null ? "" : p.text());
                            if (p.contentType() != null) partSpec.contentType(MediaType.parseMediaType(p.contentType()));
                        }
                    }
                }
                yield spec.body(BodyInserters.fromMultipartData(mb.build()));
            }

            case NONE -> spec; // 이미 위에서 리턴했지만 switch exhaustiveness용
        };
    }

    /** 편의 메서드: WebClient, 메서드, URI로 시작해 한 번에 적용 */
    public static WebClient.RequestHeadersSpec<?> prepare(WebClient client,
        HttpMethod method,
        java.net.URI uri,
        PreparedRequest request) {
        WebClient.RequestBodySpec spec = client.method(org.springframework.http.HttpMethod.valueOf(method.name())).uri(uri);
        return apply(spec, request);
    }

    /** Headers가 내부적으로 소문자 정규화되어 있어도 혹시 몰라 방어적 비교 */
    private static boolean containsHeaderIgnoreCase(Headers headers) {
        if (headers == null || headers.values() == null || headers.values().isEmpty()) return false;
        String lower = HttpHeaders.CONTENT_TYPE.toLowerCase(Locale.ROOT);
        if (headers.values().containsKey(lower)) return true;
        // 혹시 정규화를 안 했다면 마지막 안전망
        for (String k : headers.values().keySet()) {
            if (k != null && k.equalsIgnoreCase(HttpHeaders.CONTENT_TYPE)) return true;
        }
        return false;
    }
}
