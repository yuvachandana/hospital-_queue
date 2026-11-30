package com.hospital.queue.controller;

import com.hospital.queue.service.PatientService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** HTTP-level tests: status codes, JSON shape and error messages. */
@SpringBootTest
@AutoConfigureMockMvc
class PatientControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PatientService service;

    @BeforeEach
    void clean() {
        service.reset();
    }

    private static String patientJson(String id, String level) {
        return "{\"id\":\"" + id + "\",\"name\":\"Ravi Kumar\",\"age\":40,\"gender\":\"Male\",\"phone\":\"9876543210\","
                + "\"emergencyLevel\":\"" + level + "\",\"symptoms\":\"Chest pain\"}";
    }

    @Test
    @DisplayName("POST /api/patients -> 201 and GET /api/patients/{id} finds it")
    void registerAndFetch() throws Exception {
        mvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content(patientJson("P001", "CRITICAL")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("P001"))
                .andExpect(jsonPath("$.priority").value(1))
                .andExpect(jsonPath("$.status").value("WAITING"));
        mvc.perform(get("/api/patients/P001")).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Ravi Kumar"));
    }

    @Test
    @DisplayName("duplicate ID -> 409, invalid input -> 400 with field messages, unknown ID -> 404")
    void errorResponses() throws Exception {
        mvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content(patientJson("P001", "NORMAL")))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content(patientJson("P001", "NORMAL")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("A patient with ID 'P001' is already registered. Patient IDs must be unique."));
        mvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content("{\"id\":\"P2\",\"name\":\"\",\"age\":500}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.age").exists())
                .andExpect(jsonPath("$.errors.emergencyLevel").exists());
        mvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content("{\"age\":\"abc\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/patients/NOPE")).andExpect(status().isNotFound());
        mvc.perform(put("/api/patients/NOPE/priority").contentType(MediaType.APPLICATION_JSON).content("{\"emergencyLevel\":\"CRITICAL\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("queue ordering, treat-next, empty queue -> 409")
    void queueEndpoints() throws Exception {
        mvc.perform(post("/api/queue/treat-next")).andExpect(status().isConflict());
        mvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content(patientJson("N1", "NORMAL")));
        mvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content(patientJson("C1", "CRITICAL")));
        mvc.perform(get("/api/queue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].patient.id").value("C1"))
                .andExpect(jsonPath("$[0].position").value(1))
                .andExpect(jsonPath("$[1].patient.id").value("N1"));
        mvc.perform(get("/api/queue/next")).andExpect(jsonPath("$.id").value("C1"));
        mvc.perform(post("/api/queue/treat-next"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("C1"))
                .andExpect(jsonPath("$.status").value("IN_TREATMENT"));
    }

    @Test
    @DisplayName("priority update, discharge, delete and statistics")
    void priorityDischargeDelete() throws Exception {
        mvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content(patientJson("U1", "URGENT")));
        mvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content(patientJson("E1", "EMERGENCY")));
        mvc.perform(put("/api/patients/U1/priority").contentType(MediaType.APPLICATION_JSON).content("{\"emergencyLevel\":\"CRITICAL\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.changed").value(true))
                .andExpect(jsonPath("$.newQueuePosition").value(1));
        mvc.perform(post("/api/queue/treat-next")).andExpect(jsonPath("$.id").value("U1"));
        mvc.perform(post("/api/patients/U1/discharge").contentType(MediaType.APPLICATION_JSON).content("{\"treatmentNotes\":\"ok\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
        mvc.perform(post("/api/patients/E1/discharge")).andExpect(status().isConflict());
        mvc.perform(get("/api/statistics"))
                .andExpect(jsonPath("$.totalPatients").value(2))
                .andExpect(jsonPath("$.completed").value(1))
                .andExpect(jsonPath("$.waiting").value(1));
        mvc.perform(delete("/api/patients/E1")).andExpect(status().isNoContent());
        mvc.perform(get("/api/patients/E1")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("demo data, heap snapshot and hashmap lookup endpoints")
    void demoAndVisualizationEndpoints() throws Exception {
        mvc.perform(post("/api/demo/load")).andExpect(status().isOk()).andExpect(jsonPath("$.added").value(10));
        mvc.perform(get("/api/heap"))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.nodes[0].patientId").value("P001"));
        mvc.perform(get("/api/hashmap/lookup/p003"))
                .andExpect(jsonPath("$.found").value(true))
                .andExpect(jsonPath("$.patient.name").value("Suresh Kumar"));
        mvc.perform(get("/api/hashmap/lookup/ZZZ")).andExpect(jsonPath("$.found").value(false));
        mvc.perform(post("/api/heap/clear")).andExpect(jsonPath("$.removed").value(10));
    }
}
