package com.ejurevics.motolog.maintenance;

import com.ejurevics.motolog.shared.exception.BadRequestException;

import java.time.LocalDate;

public class InvalidPeriodException extends BadRequestException {

    public InvalidPeriodException(LocalDate from, LocalDate to) {
        super("A data inicial (" + from + ") não pode ser depois da data final (" + to + ").");
    }
}
