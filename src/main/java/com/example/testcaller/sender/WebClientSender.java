package com.example.testcaller.sender;

import com.example.testcaller.sender.adapter.WebClientPreparedRequestAdapter;
import com.example.testcaller.sender.adapter.WebClientRequestApplier;
import com.example.testcaller.sender.domain.prepared.PreparedRequest;
import com.example.testcaller.sender.domain.command.TestCallCommand;
import com.example.testcaller.sender.domain.command.PreparedSend;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

@Component
@RequiredArgsConstructor
public class WebClientSender implements Sender {

    private final WebClient.Builder baseBuilder;

    @Override
    public Mono<ResponseEntity<Object>> send(TestCallCommand command) {
        WebClient base = baseBuilder.build();
        // 1) URI
        URI uri = command.buildUri();

        // 2) 커넥터(타임아웃/리다이렉트)
        HttpClient http = command.buildHttpClient();

        WebClient client = base.mutate()
            .clientConnector(new ReactorClientHttpConnector(http))
            .build();

        // 3) 요청 스펙
        PreparedRequest pr = command.toPrepared();
        WebClient.RequestHeadersSpec<?> spec =
            WebClientPreparedRequestAdapter.prepare(client, command.method(), uri, pr);

        // 5) 교환 (성공/실패 모두 그대로 반환)
        return spec.exchangeToMono(cr -> {
            HttpStatusCode status = cr.statusCode();
            org.springframework.http.HttpHeaders out = new org.springframework.http.HttpHeaders();
            out.putAll(cr.headers().asHttpHeaders());
            return cr.bodyToMono(com.fasterxml.jackson.databind.JsonNode.class)
                .map(node -> ResponseEntity.status(status).headers(out).body((Object) node));
        });
    }

}
