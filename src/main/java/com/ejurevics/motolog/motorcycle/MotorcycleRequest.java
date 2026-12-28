package com.ejurevics.motolog.motorcycle;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para cadastrar ou editar uma moto")
public record MotorcycleRequest(

        @Schema(description = "Modelo da moto", example = "Honda CG 160 Fan")
        @NotBlank
        @Size(max = 100)
        String model,

        @Schema(description = "Ano-modelo (de 1900 até o ano que vem)", example = "2020")
        @NotNull
        @ModelYear
        Integer modelYear,

        @Schema(description = "Quilometragem atual", example = "15300")
        @NotNull
        @PositiveOrZero
        @Max(2_000_000)
        Integer currentKm,

        @Schema(description = "Placa opcional, no formato antigo (ABC1234) ou Mercosul (ABC1D23). "
                + "Hífen, espaços e minúsculas são aceitos e normalizados.",
                example = "ABC1D23", nullable = true)
        @Pattern(regexp = "^\\s*$|^\\s*[A-Za-z]{3}[-\\s]?[0-9][A-Za-z0-9][0-9]{2}\\s*$",
                message = "deve estar no formato ABC1234 ou ABC1D23")
        String plate
) {
}
