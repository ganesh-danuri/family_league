package com.divami.familyleague.exception;

/** Thrown when client input is malformed or unacceptable (maps to 400 Bad Request). */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
