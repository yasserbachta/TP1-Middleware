package com.app.listings.domain.exception;

/**
 * Thrown when a listing does not exist, or is hidden from the caller
 * (exercise.md Steps 2b and 3). Mapped to 404 by
 * {@link com.app.listings.web.advice.GlobalExceptionHandler}.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

}
