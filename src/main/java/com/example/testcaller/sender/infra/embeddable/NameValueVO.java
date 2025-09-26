package com.example.testcaller.sender.infra.embeddable;

import jakarta.persistence.Access;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Lob;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PROTECTED)
@Embeddable
@Getter
public class NameValueVO {
    @Column(name = "name", length = 200, nullable = false)
    private String name;

    @Lob
    @Column(name = "value_text", nullable = false)
    private String value;

    // 유틸: Map<String, List<String>> -> List<NameValueEmb>
    public static List<NameValueVO> fromMultiMap(Map<String, List<String>> map, boolean lowercaseKey) {
        if (map == null || map.isEmpty()) return List.of();
        List<NameValueVO> list = new ArrayList<>();
        map.forEach((k, vs) -> {
            if (k == null || vs == null) return;
            String key = lowercaseKey ? k.toLowerCase(Locale.ROOT) : k;
            for (String v : vs) if (v != null) list.add(new NameValueVO(key, v));
        });
        return list;
    }

    public static Map<String, List<String>> toMultiMap(List<NameValueVO> list) {
        if (list == null || list.isEmpty()) return Map.of();
        Map<String, List<String>> map = new LinkedHashMap<>();
        for (NameValueVO nv : list) {
            map.computeIfAbsent(nv.name, __ -> new ArrayList<>()).add(nv.value);
        }
        return map;
    }
}
