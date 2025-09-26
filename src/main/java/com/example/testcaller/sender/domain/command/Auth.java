package com.example.testcaller.sender.domain.command;

import com.example.testcaller.sender.domain.command.Auth.Basic;
import com.example.testcaller.sender.domain.command.Auth.Bearer;
import com.example.testcaller.sender.domain.command.Auth.None;

public sealed interface Auth permits None, Basic, Bearer {

    record None() implements Auth {

    }

    record Basic(String username, String password) implements Auth {

    }

    record Bearer(String token) implements Auth {

    }
}
