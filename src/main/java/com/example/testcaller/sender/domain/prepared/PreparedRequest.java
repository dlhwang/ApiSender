package com.example.testcaller.sender.domain.prepared;

import com.example.testcaller.sender.domain.command.Headers;
import jakarta.validation.Valid;
import java.util.Objects;

public record PreparedRequest(
    @Valid Headers headers,
    @Valid PreparedBody body
) {

    public PreparedRequest {
        Objects.requireNonNull(headers, "headers");
        Objects.requireNonNull(body, "body");
    }

    public static PreparedRequest empty() {
        return new PreparedRequest(Headers.empty(), PreparedBody.none());
    }
}
