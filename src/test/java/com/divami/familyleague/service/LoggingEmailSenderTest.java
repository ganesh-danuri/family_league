package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThatCode;

import org.junit.jupiter.api.Test;

class LoggingEmailSenderTest {

    @Test
    void send_logsWithoutThrowing() {
        assertThatCode(() -> new LoggingEmailSender().send("a@ex.com", "Subject", "Body"))
                .doesNotThrowAnyException();
    }
}
