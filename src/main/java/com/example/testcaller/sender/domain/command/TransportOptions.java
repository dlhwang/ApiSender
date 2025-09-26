package com.example.testcaller.sender.domain.command;

public record TransportOptions(
    boolean followRedirects,      // 기본 true
    int connectTimeoutMills,        // 기본 5000
    long responseTimeoutMills,       // 기본 15000
    boolean acceptCompression,    // 기본 true (gzip/deflate)
    String userAgent              // 기본 "Test-Caller/1.0"
) {

    public static final String DEFAULT_UA = "Test-Caller/1.0";
    public static final TransportOptions DEFAULT =
        new TransportOptions(true, 5_000, 15_000L, true, DEFAULT_UA);

    // 편의 팩토리
    public static TransportOptions defaults() {
        return DEFAULT;
    }
}
