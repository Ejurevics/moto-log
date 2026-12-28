package com.ejurevics.motolog.maintenance;

/**
 * Tipos de manutenção. Ao adicionar um valor, crie também uma migration
 * atualizando a constraint {@code ck_maintenance_type}.
 */
public enum MaintenanceType {
    OIL_CHANGE,
    CHAIN_KIT,
    TIRES,
    BRAKES,
    FILTERS,
    SPARK_PLUG,
    BATTERY,
    GENERAL_REVIEW,
    OTHER
}
