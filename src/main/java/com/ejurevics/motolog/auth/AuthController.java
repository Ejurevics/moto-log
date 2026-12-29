package com.ejurevics.motolog.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@Tag(name = "Login", description = "Autenticação do usuário")
class AuthController {

    private final AuthService service;

    AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/login")
    @Operation(summary = "Entrar", description = "Troca usuário e senha por um token com validade.")
    @ApiResponse(responseCode = "200", description = "Login aceito")
    @ApiResponse(responseCode = "400", description = "Usuário ou senha não informados",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Usuário ou senha inválidos",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }
}
