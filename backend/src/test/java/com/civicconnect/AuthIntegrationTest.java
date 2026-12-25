package com.civicconnect;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

class AuthIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void metaAndDepartmentsAreSeededByFlyway() throws Exception {
        mockMvc.perform(get("/api/meta"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.categories.length()").value(7))
            .andExpect(jsonPath("$.statuses.length()").value(5))
            .andExpect(jsonPath("$.departments.length()").value(7))
            .andExpect(jsonPath("$.transitions.SUBMITTED[0]").value("UNDER_REVIEW"));

        mockMvc.perform(get("/api/departments"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(7));
    }

    @Test
    void registerLoginAndMeFlowWorks() throws Exception {
        String email = "auth-flow@example.com";
        String password = "StrongPassword123!";

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", "Priya Sharma",
                    "email", email,
                    "password", password
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.tokenType").value("Bearer"))
            .andExpect(jsonPath("$.user.role").value("ROLE_CITIZEN"))
            .andExpect(jsonPath("$.user.email").value(email))
            .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
            .andReturn();

        // Duplicate email returns 409
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", "Priya Duplicate",
                    "email", email.toUpperCase(),
                    "password", password
                ))))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409));

        // Login succeeds
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", password
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = loginJson.get("token").asText();

        // /me succeeds with Bearer token
        mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.email").value(email))
            .andExpect(jsonPath("$.user.role").value("ROLE_CITIZEN"));

        // Invalid credentials return 401 JSON
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", "WrongPassword!"
                ))))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401));

        // Unauthenticated /me returns 401 JSON
        mockMvc.perform(get("/api/auth/me"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401));

        // Unused warning guard
        regResult.getResponse().getStatus();
    }
}
