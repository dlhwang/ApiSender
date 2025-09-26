package com.example.testcaller.sender;

import com.example.testcaller.sender.domain.command.PreparedSend;
import com.example.testcaller.sender.domain.command.TestCallCommand;
import org.springframework.http.ResponseEntity;
import reactor.core.publisher.Mono;

public interface Sender {
     Mono<ResponseEntity<Object>> send(TestCallCommand command);
}
