package com.example.testcaller.sender.domain.command;

import com.example.testcaller.sender.domain.prepared.PreparedBody;
import com.example.testcaller.sender.domain.prepared.PreparedBody.Part;
import com.example.testcaller.sender.domain.prepared.PreparedRequest;
import com.example.testcaller.sender.domain.command.Auth.Basic;
import com.example.testcaller.sender.domain.command.Auth.Bearer;
import com.example.testcaller.sender.domain.command.Body.Multipart;
import com.example.testcaller.sender.domain.command.HttpMethod;
import io.netty.channel.ChannelOption;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpHeaders;
import reactor.netty.http.client.HttpClient;

//@formatter:off
/*
{
  "method": "POST",
  "endpoint": {
    "urlTemplate": "https://api.example.com/v1/users/{id}",
    "pathVariables": {
      "id": "42"
    }
  },
  "query": {
    "params": {
      "include": [
        "profile",
        "roles"
      ],
      "lang": [
        "ko"
      ]
    }
  },
  "headers": {
    "values": {
      "Accept": [
        "application/json"
      ],
      "X-Correlation-Id": [
        "abc-123"
      ]
    }
  },
  "cookies": {
    "values": {
      "session": "xyz"
    }
  },
  "auth": {
    "type": "BEARER",
    "token": "eyJhbGciOi..."
  },
  "body": {
    "type": "Json",
    "object": {
      "nickname": "도리",
      "active": true
    }
  },
  "transport": {
    "followRedirects": true,
    "connectTimeoutMs": 3000,
    "responseTimeoutMs": 10000,
    "acceptCompression": true,
    "userAgent": "Test-Caller/1.0"
  }
}
 */
// @formatter:on

/**
 *
 */
public record TestCallCommand(
    @NotNull HttpMethod method,
    @Valid @NotNull Endpoint endpoint,
    @Valid QueryParams query,
    @Valid Headers headers,
    @Valid Auth auth,
    @Valid @NotNull Body body,
    @Valid @NotNull TransportOptions transport
) {

    public URI buildUri() {
        var q = query();
        return (q == null) ? endpoint.buildUri()
            : q.hasStructured() ? endpoint.buildUri(q.params())
                : q.hasRaw() ? endpoint.buildUri(q.rawQuery()) : endpoint.buildUri();
    }

    public HttpClient buildHttpClient() {
        // 2) 커넥터(타임아웃/리다이렉트)
        return HttpClient.create()
            .followRedirect(transport().followRedirects())
            .responseTimeout(Duration.ofMillis(transport().responseTimeoutMills()))
            .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, transport().connectTimeoutMills())
            .compress(transport().acceptCompression());
    }
    @Deprecated
    public void applyHeaders(HttpHeaders httpHeaders) {
        // 1) 사용자 제공 헤더 우선 병합
        if (headers() != null && headers().values() != null) {
            headers.values().forEach(httpHeaders::addAll);
        }

        // 2) User-Agent: transport
        var ua = transport().userAgent();
        httpHeaders.set(HttpHeaders.USER_AGENT, ua);

        // 3) Accept-Encoding: transport가 없거나 compression 허용이면 기본 압축 헤더 주입
        if (transport.acceptCompression()) {
            httpHeaders.set(HttpHeaders.ACCEPT_ENCODING, "gzip, deflate");
        }

        // 4) Authorization: 사용자가 이미 넣었으면 건들지 않음
        applyAuth(httpHeaders, auth());

    }

    private boolean hasAuthorization() {
        return headers() != null && headers().values().containsKey(HttpHeaders.AUTHORIZATION);
    }

    private void applyAuth(HttpHeaders h, Auth auth) {
        if (!hasAuthorization()) {
            return;
        }

        switch (auth) {
            case Basic basic -> {
                String creds = basic.username() + ":" + basic.password();
                String enc = Base64.getEncoder()
                    .encodeToString(creds.getBytes(StandardCharsets.UTF_8));
                h.set(HttpHeaders.AUTHORIZATION, "Basic " + enc);
            }
            case Bearer bearer -> h.set(HttpHeaders.AUTHORIZATION, "Bearer " + bearer.token());
            default -> throw new IllegalStateException("Unexpected value: " + auth);
        }

    }

    public PreparedRequest toPrepared() {
        // 1) 사용자 헤더 병합(키 소문자 정규화)
        Map<String, List<String>> hdrs = new LinkedHashMap<>();
        if (headers() != null && headers().values() != null) {
            headers().values().forEach((k, vs) -> {
                if (k == null || vs == null) {
                    return;
                }
                hdrs.put(k.toLowerCase(Locale.ROOT),
                    vs.stream().filter(Objects::nonNull).toList());
            });
        }

        // 2) User-Agent
        String ua = transport().userAgent();
        hdrs.putIfAbsent("user-agent", List.of(ua));

        // 3) Accept-Encoding
        boolean compress = transport().acceptCompression();
        if (compress) {
            hdrs.putIfAbsent("accept-encoding", List.of("gzip, deflate"));
        }

        // 4) Authorization: 없을 때만 auth로 채움
        if (!hasAuthorization() && auth() != null) {
            switch (auth()) {
                case Basic b -> {
                    String creds = b.username() + ":" + b.password();
                    String enc = Base64.getEncoder()
                        .encodeToString(creds.getBytes(StandardCharsets.UTF_8));
                    hdrs.put("authorization", List.of("Basic " + enc));
                }
                case Bearer br -> hdrs.put("authorization", List.of("Bearer " + br.token()));
                default -> throw new IllegalStateException("Unexpected value: " + auth);
            }
        }

        // 3) 바디 준비
        PreparedBody pb = switch (body()) {
            case Body.None n -> PreparedBody.none();
            case Body.Raw b -> new PreparedBody(
                PreparedBody.Kind.RAW,
                b.contentType(),
                b.content() == null ? "" : b.content()
            );
            case Body.Json b -> new PreparedBody(
                PreparedBody.Kind.JSON,
                "application/json",
                b.object() == null ? Map.of() : b.object()
            );
            case Body.FormUrlencoded b -> {
                Map<String, List<String>> form = new LinkedHashMap<>();
                if (b.fields() != null) {
                    b.fields().forEach((k, vs) -> {
                        if (k == null || vs == null) {
                            return;
                        }
                        form.put(k, vs.stream().filter(Objects::nonNull).toList());
                    });
                }
                yield new PreparedBody(
                    PreparedBody.Kind.FORM,
                    "application/x-www-form-urlencoded",
                    form
                );
            }
            case Body.Multipart b -> {
                List<Part> parts = getParts(b);
                yield new PreparedBody(PreparedBody.Kind.MULTIPART, null, parts);
            }
            case Body.Binary b -> new PreparedBody(
                PreparedBody.Kind.BINARY,
                b.contentType(),
                b.bytes()
            );
        };

        return new PreparedRequest(new Headers(Collections.unmodifiableMap(hdrs)), pb);
    }

    private List<Part> getParts(Multipart b) {
        List<Part> parts = new ArrayList<>();
        for (var p : b.parts()) {
            if (p == null) {
                continue;
            }
            if (p.base64() != null) {
                parts.add(new Part(
                    p.name(), p.filename(), p.contentType(),
                    p.decode(), null
                ));
            } else {
                parts.add(new Part(
                    p.name(), null, p.contentType(),
                    null, p.text() == null ? "" : p.text()
                ));
            }
        }
        return parts;
    }


}
