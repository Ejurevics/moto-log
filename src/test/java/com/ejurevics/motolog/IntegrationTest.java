package com.ejurevics.motolog;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base dos testes de integração: sobe a aplicação inteira contra um PostgreSQL real (Testcontainers)
 * e faz requisições HTTP simuladas com MockMvc. Todas as subclasses compartilham o mesmo contexto
 * e o mesmo container; o banco é limpo antes de cada teste.
 * As requisições usam um usuário simulado; o login de verdade é testado em AuthApiIntegrationTest.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser
public abstract class IntegrationTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute("TRUNCATE maintenance, motorcycle RESTART IDENTITY");
    }

    protected ResultActions postJson(String url, String json) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected long createMotorcycle(String model, int currentKm, String plate) throws Exception {
        String plateJson = plate == null ? "null" : "\"" + plate + "\"";
        String json = """
                {"model": "%s", "modelYear": 2020, "currentKm": %d, "plate": %s}
                """.formatted(model, currentKm, plateJson);
        return idOf(postJson("/motorcycles", json).andExpect(status().isCreated()));
    }

    protected ResultActions postMaintenance(long motorcycleId, String date, int km) throws Exception {
        String json = """
                {"serviceDate": "%s", "km": %d, "type": "OIL_CHANGE", "cost": 89.90}
                """.formatted(date, km);
        return postJson("/motorcycles/" + motorcycleId + "/maintenances", json);
    }

    protected long createMaintenance(long motorcycleId, String date, int km) throws Exception {
        return idOf(postMaintenance(motorcycleId, date, km).andExpect(status().isCreated()));
    }

    protected static long idOf(ResultActions result) throws Exception {
        Number id = JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }
}
