package com.ejurevics.motolog.motorcycle;

import java.util.Locale;

/** Converte entre a entidade {@link Motorcycle} e os DTOs da API. */
final class MotorcycleMapper {

    private MotorcycleMapper() {
    }

    static Motorcycle toEntity(MotorcycleRequest request) {
        return new Motorcycle(
                request.model().strip(),
                request.modelYear(),
                request.currentKm(),
                normalizePlate(request.plate()));
    }

    static void updateEntity(Motorcycle motorcycle, MotorcycleRequest request) {
        motorcycle.setModel(request.model().strip());
        motorcycle.setModelYear(request.modelYear());
        motorcycle.setCurrentKm(request.currentKm());
        motorcycle.setPlate(normalizePlate(request.plate()));
    }

    static MotorcycleResponse toResponse(Motorcycle motorcycle) {
        return new MotorcycleResponse(
                motorcycle.getId(),
                motorcycle.getModel(),
                motorcycle.getModelYear(),
                motorcycle.getCurrentKm(),
                motorcycle.getPlate());
    }

    /** "abc-1d23" vira "ABC1D23"; vazio ou só espaços vira null (placa é opcional). */
    static String normalizePlate(String plate) {
        if (plate == null || plate.isBlank()) {
            return null;
        }
        return plate.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }
}
