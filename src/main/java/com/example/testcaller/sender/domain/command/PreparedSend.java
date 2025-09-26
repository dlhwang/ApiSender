package com.example.testcaller.sender.domain.command;

import com.example.testcaller.sender.domain.prepared.PreparedRequest;
import java.net.URI;

public record PreparedSend(URI uri, PreparedRequest request, TransportOptions transport) {
    public static PreparedSend from(TestCallCommand cmd) {
        return new PreparedSend(
            cmd.buildUri(),
            cmd.toPrepared(),
            cmd.transport()
        );
    }
}
