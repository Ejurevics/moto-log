package com.ejurevics.motolog.shared.exception;

/**
 * A requisição é válida em formato, mas viola uma regra de negócio.
 * Vira HTTP 422 no {@link GlobalExceptionHandler}.
 */
public abstract class BusinessRuleException extends RuntimeException {

    protected BusinessRuleException(String message) {
        super(message);
    }
}
