package com.ejurevics.motolog.maintenance;

import com.ejurevics.motolog.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Exercita a regra de km e o filtro por período com as consultas JPQL rodando no PostgreSQL. */
class MaintenanceApiIntegrationTest extends IntegrationTest {

    @Test
    void kmRule_acceptsRetroactiveBetweenNeighbors_andRejectsOutOfSequence() throws Exception {
        long moto = createMotorcycle("CG 160", 5_000, null);
        createMaintenance(moto, "2026-03-01", 10_000);
        createMaintenance(moto, "2026-06-01", 12_000);

        postMaintenance(moto, "2026-04-01", 11_000).andExpect(status().isCreated());
        postMaintenance(moto, "2026-04-15", 10_999)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("O km 10999 é menor que o de uma manutenção anterior (11000 km)."));
        postMaintenance(moto, "2026-05-01", 12_001)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("O km 12001 é maior que o de uma manutenção posterior (12000 km)."));
    }

    @Test
    void kmRule_acceptsKmEqualToNeighbors_andDoesNotCompareSameDay() throws Exception {
        long moto = createMotorcycle("CG 160", 0, null);
        createMaintenance(moto, "2026-03-01", 10_000);

        postMaintenance(moto, "2026-03-02", 10_000).andExpect(status().isCreated());
        postMaintenance(moto, "2026-03-01", 9_000).andExpect(status().isCreated());
    }

    @Test
    void kmRule_isIsolatedPerMotorcycle() throws Exception {
        long first = createMotorcycle("CG 160", 0, null);
        long second = createMotorcycle("XRE 300", 0, null);
        createMaintenance(first, "2026-03-01", 50_000);

        postMaintenance(second, "2026-04-01", 1_000).andExpect(status().isCreated());
    }

    @Test
    void create_raisesMotorcycleKm_butNeverLowersIt() throws Exception {
        long moto = createMotorcycle("CG 160", 10_000, null);

        createMaintenance(moto, "2026-03-01", 9_000);
        mockMvc.perform(get("/motorcycles/" + moto)).andExpect(jsonPath("$.currentKm").value(10_000));

        createMaintenance(moto, "2026-06-01", 12_500);
        mockMvc.perform(get("/motorcycles/" + moto)).andExpect(jsonPath("$.currentKm").value(12_500));
    }

    @Test
    void update_ignoresItselfInKmRule() throws Exception {
        long moto = createMotorcycle("CG 160", 0, null);
        long only = createMaintenance(moto, "2026-03-01", 10_000);

        mockMvc.perform(put("/motorcycles/" + moto + "/maintenances/" + only)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"serviceDate": "2026-03-01", "km": 9000, "type": "TIRES", "cost": 450}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.km").value(9000))
                .andExpect(jsonPath("$.type").value("TIRES"));
    }

    @Test
    void update_movingToDateThatBreaksSequence_returns422() throws Exception {
        long moto = createMotorcycle("CG 160", 0, null);
        createMaintenance(moto, "2026-03-01", 10_000);
        long late = createMaintenance(moto, "2026-06-01", 12_000);

        mockMvc.perform(put("/motorcycles/" + moto + "/maintenances/" + late)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"serviceDate": "2026-02-01", "km": 12000, "type": "OIL_CHANGE", "cost": 89.90}
                                """))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void findAll_filtersByInclusivePeriod_andOrdersMostRecentFirst() throws Exception {
        long moto = createMotorcycle("CG 160", 0, null);
        createMaintenance(moto, "2026-01-31", 1_000);
        createMaintenance(moto, "2026-02-01", 2_000);
        createMaintenance(moto, "2026-03-15", 3_000);
        createMaintenance(moto, "2026-04-30", 4_000);
        createMaintenance(moto, "2026-05-01", 5_000);

        mockMvc.perform(get("/motorcycles/" + moto + "/maintenances")
                        .param("from", "2026-02-01").param("to", "2026-04-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].serviceDate").value("2026-04-30"))
                .andExpect(jsonPath("$.content[1].serviceDate").value("2026-03-15"))
                .andExpect(jsonPath("$.content[2].serviceDate").value("2026-02-01"));
    }

    @Test
    void findAll_isPaginated() throws Exception {
        long moto = createMotorcycle("CG 160", 0, null);
        for (int month = 1; month <= 5; month++) {
            createMaintenance(moto, "2026-0" + month + "-10", month * 1_000);
        }

        mockMvc.perform(get("/motorcycles/" + moto + "/maintenances").param("size", "2").param("page", "2"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].serviceDate").value("2026-01-10"))
                .andExpect(jsonPath("$.page.totalPages").value(3));
    }

    @Test
    void maintenanceOfAnotherMotorcycle_returns404() throws Exception {
        long first = createMotorcycle("CG 160", 0, null);
        long second = createMotorcycle("XRE 300", 0, null);
        long maintenance = createMaintenance(first, "2026-03-01", 1_000);

        mockMvc.perform(get("/motorcycles/" + second + "/maintenances/" + maintenance))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownMotorcycle_returns404() throws Exception {
        postMaintenance(999, "2026-03-01", 1_000).andExpect(status().isNotFound());
        mockMvc.perform(get("/motorcycles/999/maintenances")).andExpect(status().isNotFound());
    }

    @Test
    void create_withOldestAcceptedDate_appearsInListWithoutFilter() throws Exception {
        long moto = createMotorcycle("CG 160", 0, null);
        createMaintenance(moto, "1900-01-01", 0);
        postMaintenance(moto, "1899-12-31", 0).andExpect(status().isBadRequest());

        mockMvc.perform(get("/motorcycles/" + moto + "/maintenances"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].serviceDate").value("1900-01-01"));
    }
}
