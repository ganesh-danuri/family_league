package com.divami.familyleague.service;

/** Delivery boundary. The dispatcher renders body/subject, then hands off here. */
public interface EmailSender {

    /** Deliver one message. Throwing marks the EmailLog row FAILED (dispatcher catches). */
    void send(String toEmail, String subject, String body);
}
