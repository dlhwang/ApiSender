package com.example.testcaller.sender.domain.prepared;

import java.util.Objects;

public record PreparedBody(Kind kind, String contentType, Object payload) {

    public PreparedBody {
        Objects.requireNonNull(kind, "kind");
    }

    public static PreparedBody none() {
        return new PreparedBody(Kind.NONE, null, null);
    }

    public enum Kind {NONE, RAW, JSON, FORM, MULTIPART, BINARY}

    public record Part(String name, String filename, String contentType, byte[] bytes,
                       String text) {

    }

}
