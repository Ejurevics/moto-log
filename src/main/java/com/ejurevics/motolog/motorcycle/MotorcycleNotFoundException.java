package com.ejurevics.motolog.motorcycle;

import com.ejurevics.motolog.shared.exception.NotFoundException;

public class MotorcycleNotFoundException extends NotFoundException {

    public MotorcycleNotFoundException(Long id) {
        super("Moto com id " + id + " não encontrada.");
    }
}
