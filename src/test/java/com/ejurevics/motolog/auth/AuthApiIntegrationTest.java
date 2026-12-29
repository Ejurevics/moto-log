package com.ejurevics.motolog.auth;

import com.ejurevics.motolog.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Login e proteção da API de ponta a ponta, sem o usuário simulado dos outros testes. */
@WithAnonymousUser
class AuthApiIntegrationTest extends IntegrationTest {

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    @Test
    void login_returnsTokenThatOpensTheApi() throws Exception {
        String body = login(TestCredentials.USERNAME, TestCredentials.PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(43200))
                .andReturn().getResponse().getContentAsString();

        getMotorcycles(JsonPath.read(body, "$.accessToken")).andExpect(status().isOk());
    }

    @Test
    void login_withWrongPasswordOrUnknownUser_returnsTheSame401() throws Exception {
        String wrongPassword = login(TestCredentials.USERNAME, "errada")
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Usuário ou senha inválidos."))
                .andReturn().getResponse().getContentAsString();
        String unknownUser = login("ninguem", TestCredentials.PASSWORD)
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        assertThat(unknownUser).isEqualTo(wrongPassword);
    }

    @Test
    void login_withBlankFields_returns400() throws Exception {
        login("", "")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    /** Percorre todas as rotas registradas: uma rota nova que fique aberta por engano quebra este teste. */
    @Test
    void everyDataEndpoint_withoutToken_returns401() throws Exception {
        int checked = 0;
        for (var entry : handlerMapping.getHandlerMethods().entrySet()) {
            Class<?> controller = entry.getValue().getBeanType();
            if (!controller.getPackageName().startsWith("com.ejurevics.motolog")
                    || controller.equals(AuthController.class)) {
                continue;
            }
            RequestMappingInfo mapping = entry.getKey();
            for (String path : mapping.getPatternValues()) {
                for (RequestMethod method : mapping.getMethodsCondition().getMethods()) {
                    mockMvc.perform(request(HttpMethod.valueOf(method.name()), path.replaceAll("\\{\\w+}", "1")))
                            .andExpect(status().isUnauthorized());
                    checked++;
                }
            }
        }
        assertThat(checked).isGreaterThanOrEqualTo(10);
    }

    @Test
    void withoutToken_returnsProblemDetail() throws Exception {
        expectInvalidToken(mockMvc.perform(get("/motorcycles")));
    }

    @Test
    void withMalformedToken_returns401() throws Exception {
        expectInvalidToken(getMotorcycles("abc"));
    }

    @Test
    void withTokenSignedByAnotherKey_returns401() throws Exception {
        JwtEncoder otherKey = new NimbusJwtEncoder(new ImmutableSecret<>("outra-chave-com-mais-de-32-bytes!!".getBytes()));

        expectInvalidToken(getMotorcycles(token(otherKey, Instant.now().plusSeconds(600))));
    }

    /** O Spring tolera 60 segundos de diferença de relógio, por isso o token venceu há 2 minutos. */
    @Test
    void withExpiredToken_returns401() throws Exception {
        expectInvalidToken(getMotorcycles(token(jwtEncoder, Instant.now().minusSeconds(120))));
    }

    @Test
    void healthAndSwagger_areOpenWithoutToken() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    private ResultActions login(String username, String password) throws Exception {
        return postJson("/auth/login", TestCredentials.json(username, password));
    }

    private ResultActions getMotorcycles(String token) throws Exception {
        return mockMvc.perform(get("/motorcycles").header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    private static void expectInvalidToken(ResultActions result) throws Exception {
        result.andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.title").value("Não autenticado"))
                .andExpect(jsonPath("$.detail").value("Token ausente, inválido ou expirado."));
    }

    private static String token(JwtEncoder encoder, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(TestCredentials.USERNAME)
                .issuedAt(expiresAt.minusSeconds(600))
                .expiresAt(expiresAt)
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(SecurityConfig.ALGORITHM).build(), claims))
                .getTokenValue();
    }
}
