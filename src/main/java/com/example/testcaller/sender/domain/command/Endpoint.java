package com.example.testcaller.sender.domain.command;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.util.MultiValueMap;
import org.springframework.util.ObjectUtils;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

public record Endpoint(
    String base,         // 예: https://api.example.com/
    String path,        // api/users/{id}
    Map<String, String> pathVariables     // 예: {"id":"42"}
) {

    public Endpoint {
        Objects.requireNonNull(base, "urlTemplate");
        Objects.requireNonNull(path, "urlTemplate");
    }

    URI buildUri(Map<String, List<String>> queryParams) {
        // base 에 쿼리/슬래시가 있든 말든 안전하게 처리
        UriComponentsBuilder ub = UriComponentsBuilder.fromUriString(base).path(path);

        if (queryParams != null && !queryParams.isEmpty()) {
            queryParams.forEach((k, vs) -> {
                if (vs != null) {
                    vs.forEach(v -> ub.queryParam(k, v));
                }
            });
        }

        // 템플릿 확장 전엔 encode 금지. build(false)로 템플릿을 그대로 두고, expand → encode 순서
        UriComponents uc =
            ObjectUtils.isEmpty(queryParams) ? ub.build() : ub.buildAndExpand(queryParams);

        return uc.encode().toUri();
    }

    // raw query를 받아도 결국 위 공통 메서드로 보낸다
    URI buildUri(String rawQuery) {
        MultiValueMap<String, String> params = null;
        if (rawQuery != null && !rawQuery.isBlank()) {
            // 안전하게 파싱해서 MultiValueMap 으로 변환
            params = UriComponentsBuilder.fromUriString("?" + rawQuery)
                .build()
                .getQueryParams();
        }
        return buildUri(params);
    }


    /**
     * 아무것도 없이 베이스 + 경로만
     */
    URI buildUri() {
        return buildUri((String) null);
    }
}
