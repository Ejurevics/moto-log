package com.ejurevics.motolog.maintenance;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDate;

class MinServiceDateValidator implements ConstraintValidator<MinServiceDate, LocalDate> {

    @Override
    public boolean isValid(LocalDate value, ConstraintValidatorContext context) {
        return value == null || !value.isBefore(MaintenanceService.MIN_DATE);
    }
}
