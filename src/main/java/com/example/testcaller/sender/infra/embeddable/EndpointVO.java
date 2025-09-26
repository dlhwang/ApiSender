package com.example.testcaller.sender.infra.embeddable;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@AllArgsConstructor(access = AccessLevel.PROTECTED)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Embeddable
public class EndpointVO {
    @Column(name = "base_uri", length = 512, nullable = false)
    private String base;

    @Column(name = "path", length = 512, nullable = false)
    private String path;

    @ElementCollection
    @CollectionTable(name = "test_spec_pathvar", joinColumns = @JoinColumn(name = "spec_id"))
    @OrderColumn(name = "ord")
    private List<NameValueVO> pathVars = new ArrayList<>();

}