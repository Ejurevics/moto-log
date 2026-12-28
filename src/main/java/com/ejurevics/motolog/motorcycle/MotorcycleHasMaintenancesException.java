package com.ejurevics.motolog.motorcycle;

import com.ejurevics.motolog.shared.exception.ConflictException;

public class MotorcycleHasMaintenancesException extends ConflictException {

    public MotorcycleHasMaintenancesException(Long id) {
        super("A moto " + id + " tem manutenções registradas e não pode ser excluída. "
                + "Exclua as manutenções antes, se realmente quiser apagar o histórico.");
    }
}
