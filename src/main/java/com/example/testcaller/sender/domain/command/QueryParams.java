package com.example.testcaller.sender.domain.command;

import java.util.List;
import java.util.Map;

public record QueryParams(
    Map<String, List<String>> params,     // 구조화된 쿼리
    String rawQuery                        // ?a=1&b=2 형식(선택)
) {

    public static QueryParams of() {
        return new QueryParams(Map.of(), "");
    }

    public boolean hasStructured() {
        return params != null && !params.isEmpty();
    }

    public boolean hasRaw() {
        return rawQuery != null && !rawQuery.isBlank();
    }
}
