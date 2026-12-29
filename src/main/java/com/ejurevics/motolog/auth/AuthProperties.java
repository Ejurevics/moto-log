package com.ejurevics.motolog.auth;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.regex.Pattern;

/**
 * Configuração do login, lida das variáveis de ambiente. Se algo estiver faltando ou inválido,
 * a aplicação não sobe: melhor do que ficar no ar sem proteção.
 */
@Validated
@ConfigurationProperties("auth")
record AuthProperties(
        @NotBlank(message = "defina AUTH_USERNAME")
        String username,

        @NotNull(message = "defina AUTH_PASSWORD_HASH")
        String passwordHash,

        @NotNull(message = "defina JWT_SECRET")
        String jwtSecret,

        @NotNull(message = "defina JWT_EXPIRATION")
        Duration jwtExpiration) {

    /** O HS256 exige uma chave de pelo menos 256 bits (32 bytes). */
    private static final int MIN_SECRET_BYTES = 32;

    private static final Pattern BCRYPT_HASH = Pattern.compile("\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}");

    /**
     * Regra em método, e não com {@code @Pattern} no campo: o erro de inicialização mostra o valor do campo
     * inválido, e quem colocasse a senha em texto por engano a veria no log.
     */
    @AssertTrue(message = "AUTH_PASSWORD_HASH precisa ser um hash BCrypt completo, não a senha em texto")
    boolean isPasswordHashBcrypt() {
        return passwordHash == null || BCRYPT_HASH.matcher(passwordHash).matches();
    }

    @AssertTrue(message = "JWT_SECRET precisa ter pelo menos 32 bytes")
    boolean isJwtSecretLongEnough() {
        return jwtSecret == null || jwtSecretBytes().length >= MIN_SECRET_BYTES;
    }

    @AssertTrue(message = "JWT_EXPIRATION precisa ser maior que zero")
    boolean isJwtExpirationPositive() {
        return jwtExpiration == null || jwtExpiration.isPositive();
    }

    byte[] jwtSecretBytes() {
        return jwtSecret.getBytes(StandardCharsets.UTF_8);
    }

    /** O toString padrão do record mostraria o hash e a chave em logs. */
    @Override
    public String toString() {
        return "AuthProperties[username=" + username + ", jwtExpiration=" + jwtExpiration + "]";
    }
}
