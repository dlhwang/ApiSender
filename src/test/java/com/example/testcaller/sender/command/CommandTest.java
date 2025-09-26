package com.example.testcaller.sender.command;

import java.net.URI;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

class CommandTest {

    @Test
    void uriBuilderTest(){

        String base = "http://localhost:8080/";
        String path = "api/test/{id}";
        Map<String, String> pathVariables = Map.of("id", "1");


        UriComponentsBuilder ub= UriComponentsBuilder.fromUri(URI.create(base))
            .path(path);


        UriComponents uc = ub.buildAndExpand(pathVariables);


        URI uri = uc.encode().toUri();
        System.out.println(uri);
    }

}