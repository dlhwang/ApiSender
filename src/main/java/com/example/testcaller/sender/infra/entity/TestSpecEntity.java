package com.example.testcaller.sender.infra.entity;

import com.example.testcaller.sender.domain.command.HttpMethod;
import com.example.testcaller.sender.infra.embeddable.AuthVO;
import com.example.testcaller.sender.infra.embeddable.BodyVO;
import com.example.testcaller.sender.infra.embeddable.EndpointVO;
import com.example.testcaller.sender.infra.embeddable.NameValueVO;
import com.example.testcaller.sender.infra.embeddable.TransportOptionsVO;
import jakarta.persistence.Access;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * api 정보
 */
@Entity
@Table(name = "test_spec")
@AllArgsConstructor(access = AccessLevel.PROTECTED)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class TestSpecEntity {
    @Id
    @Column(length = 26, nullable = false)
    private String id; // ULID/UUID

    @Enumerated(EnumType.STRING)
    @Column(length = 10, nullable = false)
    private HttpMethod method;

    @Embedded
    private EndpointVO endpoint;

    // QueryParams.rawQuery
    @Column(name = "raw_query", length = 2000)
    private String rawQuery;

    // QueryParams.params (다중값)
    @ElementCollection
    @CollectionTable(name = "test_spec_query", joinColumns = @JoinColumn(name = "spec_id"))
    @OrderColumn(name = "ord")
    private List<NameValueVO> queryParams = new ArrayList<>();

    // Headers.values (다중값, 소문자 정규화 관례)
    @ElementCollection
    @CollectionTable(name = "test_spec_header", joinColumns = @JoinColumn(name = "spec_id"))
    @OrderColumn(name = "ord")
    private List<NameValueVO> headers = new ArrayList<>();

    @Embedded
    private AuthVO auth;

    @Embedded
    private BodyVO body;

    @Embedded
    private TransportOptionsVO transport;
}
