package com.edupulse.auth;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registerThenLoginReturnsJwt() throws Exception {
        Map<String, String> registerBody = Map.of(
                "username", "faculty_test",
                "password", "Passw0rd!",
                "fullName", "Test Faculty",
                "email", "faculty@edupulse.local",
                "role", "FACULTY"
        );

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerBody)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("faculty_test"));

        Map<String, String> loginBody = Map.of(
                "username", "faculty_test",
                "password", "Passw0rd!"
        );

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginBody)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.roles[0]").value("FACULTY"));
    }

    @Test
    void publicRegistrationCannotCreateAdmin() throws Exception {
        Map<String, String> body = Map.of(
                "username", "public_admin_attempt",
                "password", "AdminPass1",
                "fullName", "Not An Admin",
                "email", "blocked-admin@edupulse.local",
                "role", "ADMIN"
        );

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginWithWrongPasswordIsRejected() throws Exception {
        Map<String, String> registerBody = Map.of(
                "username", "student_test",
                "password", "CorrectPass1",
                "fullName", "Test Student",
                "email", "student@edupulse.local",
                "role", "STUDENT"
        );
        mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerBody)));

        Map<String, String> badLogin = Map.of("username", "student_test", "password", "WrongPass");
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badLogin)))
                .andExpect(status().isUnauthorized());
    }
}
