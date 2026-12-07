package com.ejurevics.motolog.maintenance;

import com.ejurevics.motolog.shared.exception.NotFoundException;

public class MaintenanceNotFoundException extends NotFoundException {

    public MaintenanceNotFoundException(Long id, Long motorcycleId) {
        super("Manutenção com id " + id + " não encontrada na moto " + motorcycleId + ".");
    }
}
