package com.example.testcaller.sender.domain.command;

import com.example.testcaller.sender.domain.command.Body.Binary;
import com.example.testcaller.sender.domain.command.Body.FormUrlencoded;
import com.example.testcaller.sender.domain.command.Body.Json;
import com.example.testcaller.sender.domain.command.Body.Multipart;
import com.example.testcaller.sender.domain.command.Body.Raw;
import java.util.Base64;
import java.util.List;
import java.util.Map;

public sealed interface Body permits Body.None, Raw, Json,
    FormUrlencoded, Multipart, Binary {

    record None() implements Body {

    }

    /**
     * contentType는 Headers에서 override 가능
     */
    record Raw(String contentType, String content) implements Body {

    }

    record Json(Map<String, Object> object) implements Body {

    }

    record FormUrlencoded(Map<String, List<String>> fields) implements Body {

    }

    record Multipart(List<Multipart.Part> parts) implements Body {

        public record Part(
            String name,
            String filename,
            String contentType,
            String text,          // 텍스트 파트 (binary와 동시사용 X)
            String base64         // 바이너리 파트 (text와 동시사용 X)
        ) {

            public byte[] decode() {
                return base64 == null ? null : Base64.getDecoder().decode(base64);
            }
        }
    }

    record Binary(String contentType, String base64) implements Body {

        public byte[] bytes() {
            return base64 == null ? new byte[0] : Base64.getDecoder().decode(base64);
        }
    }
}
