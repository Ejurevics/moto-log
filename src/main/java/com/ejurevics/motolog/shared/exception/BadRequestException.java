package com.ejurevics.motolog.shared.exception;

/**
 * Parâmetros da requisição inconsistentes entre si (que o Bean Validation não cobre).
 * Vira HTTP 400 no {@link GlobalExceptionHandler}.
 */
public abstract class BadRequestException extends RuntimeException {

    protected BadRequestException(String message) {
        super(message);
    }
}
