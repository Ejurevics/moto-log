package com.ejurevics.motolog.motorcycle;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Valida o ano-modelo: de {@value ModelYearValidator#MIN_YEAR} até o ano atual + 1
 * (motos do ano seguinte já são vendidas no fim do ano). Valores nulos são ignorados;
 * use {@code @NotNull} para torná-lo obrigatório.
 */
@Documented
@Constraint(validatedBy = ModelYearValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ModelYear {

    String message() default "deve estar entre 1900 e o ano que vem";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
