package com.example.testcaller.sender.infra.embeddable;


import com.example.testcaller.sender.domain.command.Body;
import com.example.testcaller.sender.domain.command.Body.Binary;
import com.example.testcaller.sender.domain.command.Body.FormUrlencoded;
import com.example.testcaller.sender.domain.command.Body.Json;
import com.example.testcaller.sender.domain.command.Body.None;
import com.example.testcaller.sender.domain.command.Body.Raw;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.OrderColumn;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Embeddable
@AllArgsConstructor(access = AccessLevel.PROTECTED)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BodyVO {

    @Enumerated(EnumType.STRING)
    @Column(name = "body_kind", length = 12, nullable = false)
    private BodyKind kind; // NONE, RAW, JSON, FORM, MULTIPART, BINARY

    @Column(name = "content_type", length = 100)
    private String contentType;

    @Lob
    @Column(name = "raw_text")
    private String rawText;

    @Lob
    @Column(name = "json_text")
    private String jsonText;

    @ElementCollection
    @CollectionTable(name = "test_spec_form", joinColumns = @JoinColumn(name = "spec_id"))
    @OrderColumn(name = "ord")
    private List<NameValueVO> formFields = new ArrayList<>();

    @Lob
    @Column(name = "binary_bytes")
    private byte[] binaryBytes;

    public enum BodyKind {NONE, RAW, JSON, FORM, MULTIPART, BINARY}

    public static BodyVO from(Body b) {
        return switch (b) {
            case None n -> new BodyVO(BodyKind.NONE, null, null, null, List.of(), null);
            case Raw r ->
                new BodyVO(BodyKind.RAW, r.contentType(), r.content(), null, List.of(), null);
            case Json json -> {
                //TODO json을 알맞게 변경필요
                Map<String, Object> object = json.object();
                yield new BodyVO(BodyKind.JSON, "application/json", null, json.object().toString(),
                    List.of(), null);
            }
            case Binary binary ->
                new BodyVO(BodyKind.BINARY, binary.contentType(), null, null, List.of(),
                    binary.bytes());
            case FormUrlencoded formUrlencoded ->
                new BodyVO(BodyKind.FORM, "application/x-www-form-urlencoded", null, null,
                    NameValueVO.fromMultiMap(formUrlencoded.fields(), false), null);
            default -> throw new IllegalStateException("Unexpected value: " + b);
        };
    }
}
