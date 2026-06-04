package com.divami.familyleague.service;

/** A fully resolved message ready to hand to the {@link EmailSender}. */
public record RenderedEmail(String toEmail, String subject, String body) {
}
