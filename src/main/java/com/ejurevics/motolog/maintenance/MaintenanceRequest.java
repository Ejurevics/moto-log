package com.ejurevics.motolog.maintenance;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Dados para registrar ou editar uma manutenção")
public record MaintenanceRequest(

        @Schema(description = "Data do serviço (de 1900 até hoje)", example = "2026-11-20")
        @NotNull
        @PastOrPresent
        @MinServiceDate
        LocalDate serviceDate,

        @Schema(description = "Quilometragem no momento do serviço", example = "15300")
        @NotNull
        @PositiveOrZero
        @Max(2_000_000)
        Integer km,

        @Schema(description = "Tipo de manutenção", example = "OIL_CHANGE")
        @NotNull
        MaintenanceType type,

        @Schema(description = "Custo em reais (0 para serviços na garantia)", example = "89.90")
        @NotNull
        @DecimalMin("0.00")
        @Digits(integer = 8, fraction = 2)
        BigDecimal cost,

        @Schema(description = "Observação opcional", example = "Óleo 10W30 semissintético", nullable = true)
        @Size(max = 500)
        String notes
) {
}
