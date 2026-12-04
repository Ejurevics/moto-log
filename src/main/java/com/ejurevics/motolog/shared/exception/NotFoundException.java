package com.ejurevics.motolog.shared.exception;

/** Recurso inexistente. Vira HTTP 404 no {@link GlobalExceptionHandler}. */
public abstract class NotFoundException extends RuntimeException {

    protected NotFoundException(String message) {
        super(message);
    }
}
