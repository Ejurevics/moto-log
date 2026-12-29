package com.ejurevics.motolog.auth;

import io.swagger.v3.oas.annotations.media.Schema;

record TokenResponse(
        @Schema(description = "Token a enviar no header Authorization das próximas requisições")
        String accessToken,

        @Schema(example = "Bearer")
        String tokenType,

        @Schema(description = "Validade do token, em segundos", example = "43200")
        long expiresIn) {
}
