package com.ejurevics.motolog.motorcycle;

import com.ejurevics.motolog.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MotorcycleApiIntegrationTest extends IntegrationTest {

    @Test
    void create_persistsNormalizedPlate_andIsReadableById() throws Exception {
        postJson("/motorcycles", """
                {"model": "  CG 160 Fan ", "modelYear": 2020, "currentKm": 15300, "plate": "abc-1d23"}
                """)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/motorcycles/1")));

        mockMvc.perform(get("/motorcycles/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.model").value("CG 160 Fan"))
                .andExpect(jsonPath("$.plate").value("ABC1D23"));
    }

    @Test
    void create_withSamePlateInAnotherFormat_returns409() throws Exception {
        createMotorcycle("CG 160", 0, "ABC1234");

        postJson("/motorcycles", """
                {"model": "Outra", "modelYear": 2021, "currentKm": 0, "plate": "abc 1234"}
                """)
                .andExpect(status().isConflict());
    }

    @Test
    void create_severalWithoutPlate_isAllowed() throws Exception {
        createMotorcycle("CG 160", 0, null);
        createMotorcycle("XRE 300", 0, null);

        mockMvc.perform(get("/motorcycles"))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    void findAll_isPaginatedAndOrderedByModel() throws Exception {
        createMotorcycle("XRE 300", 0, null);
        createMotorcycle("CG 160", 0, null);
        createMotorcycle("Fazer 250", 0, null);

        mockMvc.perform(get("/motorcycles").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].model").value("CG 160"))
                .andExpect(jsonPath("$.content[1].model").value("Fazer 250"))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.totalPages").value(2));

        mockMvc.perform(get("/motorcycles").param("size", "2").param("page", "1"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].model").value("XRE 300"));
    }

    @Test
    void findAll_withSizeAboveMax_isCappedAt100() throws Exception {
        mockMvc.perform(get("/motorcycles").param("size", "500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(100));
    }

    @Test
    void update_withKmBelowHighestMaintenance_returns422() throws Exception {
        long id = createMotorcycle("CG 160", 10_000, null);
        createMaintenance(id, "2026-03-01", 12_000);

        mockMvc.perform(put("/motorcycles/" + id).contentType(MediaType.APPLICATION_JSON).content("""
                        {"model": "CG 160", "modelYear": 2020, "currentKm": 11999}
                        """))
                .andExpect(status().isUnprocessableContent());

        mockMvc.perform(put("/motorcycles/" + id).contentType(MediaType.APPLICATION_JSON).content("""
                        {"model": "CG 160", "modelYear": 2020, "currentKm": 12000}
                        """))
                .andExpect(status().isOk());
    }

    @Test
    void delete_withHistory_returns409_andWorksAfterRemovingMaintenances() throws Exception {
        long id = createMotorcycle("CG 160", 0, null);
        long maintenanceId = createMaintenance(id, "2026-03-01", 1_000);

        mockMvc.perform(delete("/motorcycles/" + id))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/motorcycles/" + id + "/maintenances/" + maintenanceId))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/motorcycles/" + id))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/motorcycles/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    void findAll_withLargestPageAndSize_returnsEmptyPage() throws Exception {
        mockMvc.perform(get("/motorcycles").param("page", "1000000").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }
}
