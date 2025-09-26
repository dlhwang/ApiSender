package com.example.testcaller.sender.adapter;

import com.example.testcaller.sender.domain.prepared.PreparedBody;
import com.example.testcaller.sender.domain.prepared.PreparedRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

public final class WebClientRequestApplier {
    private WebClientRequestApplier() {}

    public static WebClient.RequestHeadersSpec<?> apply(
        WebClient.RequestBodySpec spec, PreparedRequest pr) {

        // Headers
        if (!pr.headers().values().isEmpty()) {
            spec.headers(h -> pr.headers().values().forEach((k, vs) -> vs.forEach(v -> h.add(k, v))));
        }

        // Body
        PreparedBody pb = pr.body();
        if (pb.contentType() != null) spec.header(HttpHeaders.CONTENT_TYPE, pb.contentType());
        return switch (pb.kind()) {
            case NONE -> spec;
            case RAW, JSON, BINARY -> spec.bodyValue(pb.payload());
            case FORM -> {
                var form = new LinkedMultiValueMap<String, String>();
                Map<String, List<String>> map = (Map<String, List<String>>) pb.payload();
                map.forEach((k, vs) -> vs.forEach(v -> form.add(k, v)));
                yield spec.body(BodyInserters.fromFormData(form));
            }
            case MULTIPART -> {
                var mb = new MultipartBodyBuilder();
                @SuppressWarnings("unchecked")
                var parts = (List<PreparedBody.Part>) pb.payload();
                for (var p : parts) {
                    if (p.bytes() != null) {
                        var part = mb.part(p.name(), p.bytes());
                        if (p.filename() != null) part.filename(p.filename());
                        if (p.contentType() != null) part.contentType(MediaType.parseMediaType(p.contentType()));
                    } else {
                        var part = mb.part(p.name(), p.text());
                        if (p.contentType() != null) part.contentType(MediaType.parseMediaType(p.contentType()));
                    }
                }
                yield spec.body(BodyInserters.fromMultipartData(mb.build()));
            }
        };
    }
}

