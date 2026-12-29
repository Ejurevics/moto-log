package com.ejurevics.motolog.maintenance;

import com.ejurevics.motolog.auth.SecurityConfig;
import com.ejurevics.motolog.motorcycle.MotorcycleNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MaintenanceController.class)
@Import(SecurityConfig.class)
@WithMockUser
class MaintenanceControllerTest {

    private static final String BASE = "/motorcycles/1/maintenances";
    private static final String VALID_BODY = """
            {"serviceDate": "2026-11-20", "km": 15300, "type": "OIL_CHANGE", "cost": 89.90, "notes": "Óleo 10W30"}
            """;
    private static final MaintenanceResponse RESPONSE = new MaintenanceResponse(
            10L, 1L, LocalDate.of(2026, 11, 20), 15300, MaintenanceType.OIL_CHANGE, new BigDecimal("89.90"), "Óleo 10W30");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MaintenanceService service;

    @Test
    void create_returns201WithLocationAndIsoDate() throws Exception {
        when(service.create(eq(1L), any())).thenReturn(RESPONSE);

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/motorcycles/1/maintenances/10"))
                .andExpect(jsonPath("$.serviceDate").value("2026-11-20"))
                .andExpect(jsonPath("$.type").value("OIL_CHANGE"))
                .andExpect(jsonPath("$.cost").value(89.90));
    }

    @Test
    void create_withMissingFields_returns400() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.serviceDate").exists())
                .andExpect(jsonPath("$.errors.km").exists())
                .andExpect(jsonPath("$.errors.type").exists())
                .andExpect(jsonPath("$.errors.cost").exists())
                .andExpect(jsonPath("$.errors.notes").doesNotExist());
        verifyNoInteractions(service);
    }

    @Test
    void create_withFutureDate_returns400() throws Exception {
        String body = """
                {"serviceDate": "%s", "km": 100, "type": "OIL_CHANGE", "cost": 10}
                """.formatted(LocalDate.now().plusDays(1));

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.serviceDate").exists());
    }

    @Test
    void create_withTodayAndZeroCost_isAccepted() throws Exception {
        String body = """
                {"serviceDate": "%s", "km": 100, "type": "GENERAL_REVIEW", "cost": 0}
                """.formatted(LocalDate.now());
        when(service.create(eq(1L), any())).thenReturn(RESPONSE);

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void create_withInvalidCost_returns400() throws Exception {
        for (String cost : List.of("-0.01", "10.999", "123456789.00")) {
            String body = """
                    {"serviceDate": "2026-11-20", "km": 100, "type": "OIL_CHANGE", "cost": %s}
                    """.formatted(cost);

            mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.cost").exists());
        }
    }

    @Test
    void create_withNotesTooLong_returns400() throws Exception {
        String body = """
                {"serviceDate": "2026-11-20", "km": 100, "type": "OIL_CHANGE", "cost": 10, "notes": "%s"}
                """.formatted("x".repeat(501));

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.notes").exists());
    }

    @Test
    void create_withUnknownType_returns400() throws Exception {
        String body = """
                {"serviceDate": "2026-11-20", "km": 100, "type": "WASH", "cost": 10}
                """;

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void create_withKmOutOfSequence_returns422() throws Exception {
        when(service.create(eq(1L), any())).thenThrow(KmOutOfSequenceException.lowerThanPrevious(9000, 10000));

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.title").value("Regra de negócio violada"))
                .andExpect(jsonPath("$.detail").value("O km 9000 é menor que o de uma manutenção anterior (10000 km)."));
    }

    @Test
    void create_whenMotorcycleMissing_returns404() throws Exception {
        when(service.create(eq(1L), any())).thenThrow(new MotorcycleNotFoundException(1L));

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isNotFound());
    }

    @Test
    void findAll_withoutParams_passesNullsAndDefaultPage() throws Exception {
        when(service.findAll(eq(1L), isNull(), isNull(), eq(0), eq(20)))
                .thenReturn(new PageImpl<>(List.of(RESPONSE), PageRequest.of(0, 20), 1));

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(10))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void findAll_withPeriodAndPage_parsesParams() throws Exception {
        when(service.findAll(1L, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30), 1, 10))
                .thenReturn(Page.empty(PageRequest.of(1, 10)));

        mockMvc.perform(get(BASE).param("from", "2026-01-01").param("to", "2026-06-30")
                        .param("page", "1").param("size", "10"))
                .andExpect(status().isOk());

        verify(service).findAll(1L, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30), 1, 10);
    }

    @Test
    void findAll_withNegativePage_returns400() throws Exception {
        mockMvc.perform(get(BASE).param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").exists());
        verifyNoInteractions(service);
    }

    @Test
    void findAll_withInvalidDateFormat_returns400() throws Exception {
        mockMvc.perform(get(BASE).param("from", "01/01/2026"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void findAll_withFromAfterTo_returns400() throws Exception {
        LocalDate from = LocalDate.of(2026, 6, 30);
        LocalDate to = LocalDate.of(2026, 1, 1);
        when(service.findAll(1L, from, to, 0, 20)).thenThrow(new InvalidPeriodException(from, to));

        mockMvc.perform(get(BASE).param("from", "2026-06-30").param("to", "2026-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Requisição inválida"));
    }

    @Test
    void findById_whenMissing_returns404() throws Exception {
        when(service.findById(1L, 99L)).thenThrow(new MaintenanceNotFoundException(99L, 1L));

        mockMvc.perform(get(BASE + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Manutenção com id 99 não encontrada na moto 1."));
    }

    @Test
    void update_returns200() throws Exception {
        when(service.update(eq(1L), eq(10L), any())).thenReturn(RESPONSE);

        mockMvc.perform(put(BASE + "/10").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.km").value(15300));
    }

    @Test
    void delete_returns204() throws Exception {
        mockMvc.perform(delete(BASE + "/10"))
                .andExpect(status().isNoContent());
        verify(service).delete(1L, 10L);
    }

    @Test
    void delete_whenMissing_returns404() throws Exception {
        doThrow(new MaintenanceNotFoundException(99L, 1L)).when(service).delete(1L, 99L);

        mockMvc.perform(delete(BASE + "/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void create_withDateBefore1900_returns400() throws Exception {
        String body = """
                {"serviceDate": "1899-12-31", "km": 100, "type": "OIL_CHANGE", "cost": 10}
                """;

        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.serviceDate").value("deve ser a partir de 01/01/1900"));
        verifyNoInteractions(service);
    }

    @Test
    void findAll_withPageAboveMax_returns400() throws Exception {
        mockMvc.perform(get(BASE).param("page", "1000001"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").exists());
        verifyNoInteractions(service);
    }
}
