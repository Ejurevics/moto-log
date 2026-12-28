package com.ejurevics.motolog.motorcycle;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.Year;

class ModelYearValidator implements ConstraintValidator<ModelYear, Integer> {

    static final int MIN_YEAR = 1900;

    @Override
    public boolean isValid(Integer value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        int maxYear = Year.now().getValue() + 1;
        return value >= MIN_YEAR && value <= maxYear;
    }
}
