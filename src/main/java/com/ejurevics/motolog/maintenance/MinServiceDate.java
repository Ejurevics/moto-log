package com.ejurevics.motolog.maintenance;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Valida que a data do serviço não é anterior a {@link MaintenanceService#MIN_DATE}, o limite inicial
 * da listagem sem filtro: uma data menor seria gravada, mas não apareceria na lista.
 * Valores nulos são ignorados; use {@code @NotNull} para tornar a data obrigatória.
 */
@Documented
@Constraint(validatedBy = MinServiceDateValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface MinServiceDate {

    String message() default "deve ser a partir de 01/01/1900";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
