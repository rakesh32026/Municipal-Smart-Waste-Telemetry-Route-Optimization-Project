package com.ecoclean.route.exception;

/**
 * Exception thrown when route requests fail domain validation.
 */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}

