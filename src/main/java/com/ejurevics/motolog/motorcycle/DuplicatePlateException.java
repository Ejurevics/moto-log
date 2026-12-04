package com.ejurevics.motolog.motorcycle;

import com.ejurevics.motolog.shared.exception.ConflictException;

public class DuplicatePlateException extends ConflictException {

    public DuplicatePlateException(String plate) {
        super("Já existe uma moto com a placa " + plate + ".");
    }
}
