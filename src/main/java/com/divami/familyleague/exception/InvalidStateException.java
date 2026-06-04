package com.divami.familyleague.exception;

/** Thrown when an operation is illegal for the current state (e.g. an invalid status transition). */
public class InvalidStateException extends RuntimeException {

    public InvalidStateException(String message) {
        super(message);
    }
}
