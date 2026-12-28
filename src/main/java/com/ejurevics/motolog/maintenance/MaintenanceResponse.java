package com.ejurevics.motolog.maintenance;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Manutenção registrada")
public record MaintenanceResponse(

        @Schema(example = "1")
        Long id,

        @Schema(example = "1")
        Long motorcycleId,

        @Schema(example = "2026-11-20")
        LocalDate serviceDate,

        @Schema(example = "15300")
        Integer km,

        @Schema(example = "OIL_CHANGE")
        MaintenanceType type,

        @Schema(example = "89.90")
        BigDecimal cost,

        @Schema(example = "Óleo 10W30 semissintético", nullable = true)
        String notes
) {
}
