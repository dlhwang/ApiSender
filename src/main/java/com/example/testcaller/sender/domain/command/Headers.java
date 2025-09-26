package com.example.testcaller.sender.domain.command;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public record Headers(
    Map<String, List<String>> values      // 다중값 헤더까지 고려
) {

    public Headers {
        Objects.requireNonNull(values, "Must not be null values");
    }

    public static Headers empty() {
        return new Headers(Map.of());
    }

    // JSON 기본 세트
    // Content-Type, Accept, Accept-Encoding까지 깔아준다.
    public static Headers jsonDefaults() {
        return new Headers(Map.of(
            "content-type", List.of("application/json"),
            "accept", List.of("application/json"),
            "accept-encoding", List.of("gzip", "deflate")
        ));
    }

    // x-www-form-urlencoded 기본 세트
    public static Headers formUrlencodedDefaults() {
        return new Headers(Map.of(
            "content-type", List.of("application/x-www-form-urlencoded"),
            "accept-encoding", List.of("gzip", "deflate")
        ));
    }

    // text/plain 기본 세트
    public static Headers plainTextDefaults() {
        return new Headers(Map.of(
            "content-type", List.of("text/plain; charset=utf-8"),
            "accept-encoding", List.of("gzip", "deflate")
        ));
    }
}
