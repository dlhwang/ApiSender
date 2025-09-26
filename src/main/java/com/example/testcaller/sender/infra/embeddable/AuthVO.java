package com.example.testcaller.sender.infra.embeddable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@AllArgsConstructor(access = AccessLevel.PROTECTED)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Embeddable
@Getter
public class AuthVO {
    @Enumerated(EnumType.STRING)
    @Column(name = "auth_type", length = 10, nullable = false)
    private AuthType type; // NONE, BASIC, BEARER

    @Column(name = "basic_username", length = 200)
    private String basicUsername;

    @Column(name = "basic_password", length = 400)
    private String basicPassword;

    @Column(name = "bearer_token", length = 1000)
    private String bearerToken;

    public enum AuthType { NONE, BASIC, BEARER }

    public static AuthVO none() {
        AuthVO a = new AuthVO(); a.type = AuthType.NONE; return a;
    }

    public static AuthVO basic(String basicUsername, String basicPassword) {
        return new AuthVO(AuthType.BASIC, basicUsername, basicPassword, null);
    }

    public static AuthVO bearer(String bearerToken) {
        return new AuthVO(AuthType.BASIC, null, null, bearerToken);
    }
}
