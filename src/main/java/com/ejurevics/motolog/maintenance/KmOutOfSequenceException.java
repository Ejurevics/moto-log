package com.ejurevics.motolog.maintenance;

import com.ejurevics.motolog.shared.exception.BusinessRuleException;

/** O km informado quebra a ordem cronológica das manutenções da moto. */
public class KmOutOfSequenceException extends BusinessRuleException {

    private KmOutOfSequenceException(String message) {
        super(message);
    }

    static KmOutOfSequenceException lowerThanPrevious(int km, int previousKm) {
        return new KmOutOfSequenceException("O km " + km
                + " é menor que o de uma manutenção anterior (" + previousKm + " km).");
    }

    static KmOutOfSequenceException higherThanNext(int km, int nextKm) {
        return new KmOutOfSequenceException("O km " + km
                + " é maior que o de uma manutenção posterior (" + nextKm + " km).");
    }
}
