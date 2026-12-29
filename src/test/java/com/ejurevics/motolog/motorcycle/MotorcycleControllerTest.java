package com.ejurevics.motolog.motorcycle;

import com.ejurevics.motolog.auth.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Year;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MotorcycleController.class)
@Import(SecurityConfig.class)
@WithMockUser
class MotorcycleControllerTest {

    private static final String VALID_BODY = """
            {"model": "CG 160", "modelYear": 2020, "currentKm": 15300, "plate": "ABC1D23"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MotorcycleService service;

    @Test
    void create_returns201WithLocation() throws Exception {
        when(service.create(any())).thenReturn(new MotorcycleResponse(1L, "CG 160", 2020, 15300, "ABC1D23"));

        mockMvc.perform(post("/motorcycles").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/motorcycles/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.plate").value("ABC1D23"));
    }

    @Test
    void create_withMissingFields_returns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/motorcycles").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Dados inválidos"))
                .andExpect(jsonPath("$.errors.model").value("não deve estar em branco"))
                .andExpect(jsonPath("$.errors.modelYear").exists())
                .andExpect(jsonPath("$.errors.currentKm").exists())
                .andExpect(jsonPath("$.errors.plate").doesNotExist());
        verifyNoInteractions(service);
    }

    @Test
    void create_withYearBefore1900_returns400() throws Exception {
        String body = """
                {"model": "CG 160", "modelYear": 1899, "currentKm": 0}
                """;

        mockMvc.perform(post("/motorcycles").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.modelYear").exists());
    }

    @Test
    void create_withNextYear_isAccepted() throws Exception {
        int nextYear = Year.now().getValue() + 1;
        String body = """
                {"model": "CG 160", "modelYear": %d, "currentKm": 0}
                """.formatted(nextYear);
        when(service.create(any())).thenReturn(new MotorcycleResponse(1L, "CG 160", nextYear, 0, null));

        mockMvc.perform(post("/motorcycles").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void create_withYearTwoYearsAhead_returns400() throws Exception {
        String body = """
                {"model": "CG 160", "modelYear": %d, "currentKm": 0}
                """.formatted(Year.now().getValue() + 2);

        mockMvc.perform(post("/motorcycles").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.modelYear").exists());
    }

    @Test
    void create_withNegativeOrHugeKm_returns400() throws Exception {
        for (int km : new int[] {-1, 2_000_001}) {
            String body = """
                    {"model": "CG 160", "modelYear": 2020, "currentKm": %d}
                    """.formatted(km);

            mockMvc.perform(post("/motorcycles").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.currentKm").exists());
        }
    }

    @Test
    void create_acceptsOldAndMercosulPlateFormats() throws Exception {
        when(service.create(any())).thenReturn(new MotorcycleResponse(1L, "CG 160", 2020, 0, "ABC1234"));

        for (String plate : List.of("ABC1234", "abc-1234", "ABC1D23", "abc 1d23")) {
            String body = """
                    {"model": "CG 160", "modelYear": 2020, "currentKm": 0, "plate": "%s"}
                    """.formatted(plate);

            mockMvc.perform(post("/motorcycles").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isCreated());
        }
    }

    @Test
    void create_withInvalidPlate_returns400() throws Exception {
        for (String plate : List.of("AB1234", "ABCD123", "1BC1234", "ABC12345")) {
            String body = """
                    {"model": "CG 160", "modelYear": 2020, "currentKm": 0, "plate": "%s"}
                    """.formatted(plate);

            mockMvc.perform(post("/motorcycles").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.plate").exists());
        }
    }

    @Test
    void create_withDuplicatePlate_returns409() throws Exception {
        when(service.create(any())).thenThrow(new DuplicatePlateException("ABC1D23"));

        mockMvc.perform(post("/motorcycles").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("Já existe uma moto com a placa ABC1D23."));
    }

    @Test
    void create_withMalformedJson_returns400() throws Exception {
        mockMvc.perform(post("/motorcycles").contentType(MediaType.APPLICATION_JSON).content("{\"model\": "))
                .andExpect(status().isBadRequest());
    }

    @Test
    void findAll_returnsPageWithMetadataAndDefaults() throws Exception {
        when(service.findAll(0, 20)).thenReturn(new PageImpl<>(List.of(
                new MotorcycleResponse(1L, "CG 160", 2020, 100, null),
                new MotorcycleResponse(2L, "XRE 300", 2023, 200, "ABC1D23")), PageRequest.of(0, 20), 2));

        mockMvc.perform(get("/motorcycles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[1].model").value("XRE 300"))
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.totalElements").value(2))
                .andExpect(jsonPath("$.page.totalPages").value(1));
    }

    @Test
    void findAll_passesPageParams() throws Exception {
        when(service.findAll(2, 5)).thenReturn(Page.empty(PageRequest.of(2, 5)));

        mockMvc.perform(get("/motorcycles").param("page", "2").param("size", "5"))
                .andExpect(status().isOk());

        verify(service).findAll(2, 5);
    }

    @Test
    void findAll_withInvalidPageParams_returns400() throws Exception {
        mockMvc.perform(get("/motorcycles").param("page", "-1").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").exists())
                .andExpect(jsonPath("$.errors.size").exists());
        verifyNoInteractions(service);
    }

    @Test
    void findById_returns200() throws Exception {
        when(service.findById(1L)).thenReturn(new MotorcycleResponse(1L, "CG 160", 2020, 100, null));

        mockMvc.perform(get("/motorcycles/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.model").value("CG 160"));
    }

    @Test
    void findById_whenMissing_returns404ProblemDetail() throws Exception {
        when(service.findById(99L)).thenThrow(new MotorcycleNotFoundException(99L));

        mockMvc.perform(get("/motorcycles/99"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.title").value("Recurso não encontrado"))
                .andExpect(jsonPath("$.detail").value("Moto com id 99 não encontrada."));
    }

    @Test
    void findById_withNonNumericId_returns400() throws Exception {
        mockMvc.perform(get("/motorcycles/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void update_returns200() throws Exception {
        when(service.update(eq(1L), any())).thenReturn(new MotorcycleResponse(1L, "CG 160", 2020, 15300, "ABC1D23"));

        mockMvc.perform(put("/motorcycles/1").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentKm").value(15300));
    }

    @Test
    void update_withInvalidBody_returns400() throws Exception {
        mockMvc.perform(put("/motorcycles/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void delete_returns204() throws Exception {
        mockMvc.perform(delete("/motorcycles/1"))
                .andExpect(status().isNoContent());
        verify(service).delete(1L);
    }

    @Test
    void update_withKmBelowLastMaintenance_returns422() throws Exception {
        when(service.update(eq(1L), any())).thenThrow(new KmBelowLastMaintenanceException(15300, 16000));

        mockMvc.perform(put("/motorcycles/1").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.title").value("Regra de negócio violada"));
    }

    @Test
    void delete_withMaintenances_returns409() throws Exception {
        doThrow(new MotorcycleHasMaintenancesException(1L)).when(service).delete(1L);

        mockMvc.perform(delete("/motorcycles/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.startsWith("A moto 1 tem manutenções")));
    }

    @Test
    void delete_whenMissing_returns404() throws Exception {
        doThrow(new MotorcycleNotFoundException(99L)).when(service).delete(99L);

        mockMvc.perform(delete("/motorcycles/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void findAll_withPageAboveMax_returns400() throws Exception {
        mockMvc.perform(get("/motorcycles").param("page", "1000001"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").exists());
        verifyNoInteractions(service);
    }

    /** Duas requisições simultâneas com a mesma placa: o UNIQUE do banco barra a segunda e a API devolve 409. */
    @Test
    void create_whenDatabaseConstraintIsViolated_returns409WithoutLeakingDetails() throws Exception {
        when(service.create(any())).thenThrow(new DataIntegrityViolationException("uk_motorcycle_plate"));

        mockMvc.perform(post("/motorcycles").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflito"))
                .andExpect(content().string(not(containsString("uk_motorcycle_plate"))));
    }

    @Test
    void findById_whenUnexpectedError_returns500WithoutLeakingDetails() throws Exception {
        when(service.findById(1L)).thenThrow(new IllegalStateException("detalhe interno"));

        mockMvc.perform(get("/motorcycles/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.title").value("Erro interno"))
                .andExpect(content().string(not(containsString("detalhe interno"))));
    }
}
