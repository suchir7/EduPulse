package com.edupulse.student;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Simulates the api-gateway by setting X-Auth-User / X-Auth-Roles directly -
 * that's exactly what HeaderAuthFilter expects to see on every request.
 */
@SpringBootTest
@AutoConfigureMockMvc
class StudentControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void facultyCanCreateAndFetchStudent() throws Exception {
        Map<String, Object> body = Map.of(
                "rollNumber", "2024CSE001",
                "fullName", "Asha Rao",
                "email", "asha@example.com",
                "department", "CSE",
                "semester", 5,
                "academicYear", "2026-2027",
                "batch", "2024-2028"
        );

        mockMvc.perform(post("/students")
                        .header("X-Auth-User", "faculty1")
                        .header("X-Auth-Roles", "FACULTY")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rollNumber").value("2024CSE001"));

        mockMvc.perform(get("/students/roll/2024CSE001")
                        .header("X-Auth-User", "student1")
                        .header("X-Auth-Roles", "STUDENT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Asha Rao"));
    }

    @Test
    void studentCannotCreateStudent() throws Exception {
        Map<String, Object> body = Map.of(
                "rollNumber", "2024CSE002",
                "fullName", "Ravi Kumar",
                "department", "CSE"
        );

        mockMvc.perform(post("/students")
                        .header("X-Auth-User", "student1")
                        .header("X-Auth-Roles", "STUDENT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isForbidden());
    }

    @Test
    void requestWithoutGatewayHeadersIsUnauthenticated() throws Exception {
        mockMvc.perform(get("/students/1"))
                .andExpect(status().isUnauthorized());
    }
}
