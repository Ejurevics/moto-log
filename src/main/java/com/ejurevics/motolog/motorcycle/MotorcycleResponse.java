package com.ejurevics.motolog.motorcycle;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Moto cadastrada")
public record MotorcycleResponse(

        @Schema(example = "1")
        Long id,

        @Schema(example = "Honda CG 160 Fan")
        String model,

        @Schema(example = "2020")
        Integer modelYear,

        @Schema(example = "15300")
        Integer currentKm,

        @Schema(example = "ABC1D23", nullable = true)
        String plate
) {
}
