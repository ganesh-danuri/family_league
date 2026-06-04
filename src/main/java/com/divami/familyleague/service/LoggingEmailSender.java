package com.divami.familyleague.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Default sender: logs the message instead of hitting SMTP. Keeps the system runnable with no mail
 * credentials in the repo (vision 139). For real delivery, add a JavaMailSender-backed EmailSender
 * marked @Primary (or profile-scoped) — the outbox, rendering and audit trail stay unchanged.
 */
@Component
public class LoggingEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingEmailSender.class);

    @Override
    public void send(String toEmail, String subject, String body) {
        log.info("[EMAIL] to={} subject=\"{}\" body=\"{}\"", toEmail, subject, body);
    }
}
