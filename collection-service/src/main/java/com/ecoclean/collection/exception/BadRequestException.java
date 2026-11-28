package com.ecoclean.collection.exception;

/**
 * Exception thrown when collection task requests fail domain validation.
 */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}

