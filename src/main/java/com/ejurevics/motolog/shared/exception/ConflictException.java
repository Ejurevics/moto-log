package com.ejurevics.motolog.shared.exception;

/** A operação conflita com o estado atual dos dados. Vira HTTP 409 no {@link GlobalExceptionHandler}. */
public abstract class ConflictException extends RuntimeException {

    protected ConflictException(String message) {
        super(message);
    }
}
