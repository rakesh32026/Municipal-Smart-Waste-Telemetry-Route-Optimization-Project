package com.ecoclean.bin.exception;

/**
 * Exception thrown when bin monitoring input fails domain validation.
 */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}

