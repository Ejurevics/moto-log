package com.ejurevics.motolog.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

record LoginRequest(
        @Schema(example = "usuario")
        @NotBlank
        String username,

        @Schema(example = "senha-de-exemplo", format = "password")
        @NotBlank
        String password) {

    /** O toString padrão do record mostraria a senha em logs. */
    @Override
    public String toString() {
        return "LoginRequest[username=" + username + "]";
    }
}
