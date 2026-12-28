package com.ejurevics.motolog.maintenance;

import com.ejurevics.motolog.motorcycle.Motorcycle;

/** Converte entre a entidade {@link Maintenance} e os DTOs da API. */
final class MaintenanceMapper {

    private MaintenanceMapper() {
    }

    static Maintenance toEntity(Motorcycle motorcycle, MaintenanceRequest request) {
        return new Maintenance(
                motorcycle,
                request.serviceDate(),
                request.km(),
                request.type(),
                request.cost(),
                normalizeNotes(request.notes()));
    }

    static void updateEntity(Maintenance maintenance, MaintenanceRequest request) {
        maintenance.setServiceDate(request.serviceDate());
        maintenance.setKm(request.km());
        maintenance.setType(request.type());
        maintenance.setCost(request.cost());
        maintenance.setNotes(normalizeNotes(request.notes()));
    }

    static MaintenanceResponse toResponse(Maintenance maintenance) {
        return new MaintenanceResponse(
                maintenance.getId(),
                maintenance.getMotorcycle().getId(),
                maintenance.getServiceDate(),
                maintenance.getKm(),
                maintenance.getType(),
                maintenance.getCost(),
                maintenance.getNotes());
    }

    /** Observação vazia ou só com espaços vira null. */
    private static String normalizeNotes(String notes) {
        return notes == null || notes.isBlank() ? null : notes.strip();
    }
}
