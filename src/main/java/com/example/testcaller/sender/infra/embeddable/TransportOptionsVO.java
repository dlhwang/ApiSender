package com.example.testcaller.sender.infra.embeddable;

import com.example.testcaller.sender.domain.command.TransportOptions;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@AllArgsConstructor(access = AccessLevel.PROTECTED)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Embeddable
@Getter
public class TransportOptionsVO {
    @Column(name = "follow_redirects", nullable = false)
    private boolean followRedirects;

    @Column(name = "connect_timeout_mills", nullable = false)
    private int connectTimeoutMills;

    @Column(name = "response_timeout_mills", nullable = false)
    private long responseTimeoutMills;

    @Column(name = "accept_compression", nullable = false)
    private boolean acceptCompression;

    @Column(name = "user_agent", length = 200, nullable = false)
    private String userAgent;

    public static TransportOptionsVO from(TransportOptions o) {
        return new TransportOptionsVO(
            o.followRedirects(),
            o.connectTimeoutMills(),
            o.responseTimeoutMills(),
            o.acceptCompression(),
            o.userAgent()
        );
    }
}
