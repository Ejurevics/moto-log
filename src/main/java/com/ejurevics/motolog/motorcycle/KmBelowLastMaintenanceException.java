package com.ejurevics.motolog.motorcycle;

import com.ejurevics.motolog.shared.exception.BusinessRuleException;

public class KmBelowLastMaintenanceException extends BusinessRuleException {

    public KmBelowLastMaintenanceException(int km, int maxMaintenanceKm) {
        super("O km atual (" + km + ") não pode ser menor que o da manutenção de maior km ("
                + maxMaintenanceKm + " km).");
    }
}
