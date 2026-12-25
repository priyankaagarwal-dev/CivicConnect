package com.civicconnect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.civicconnect.entity.Role;
import com.civicconnect.entity.User;
import com.civicconnect.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

class ComplaintLifecycleIntegrationTest extends BaseIntegrationTest {

    private static final byte[] VALID_PNG = new byte[] {
        (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
    };

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String registerAndGetToken(String name, String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", name,
                    "email", email,
                    "password", password
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private String ensureAdminAndGetToken(String email, String password) throws Exception {
        if (!userRepository.existsByEmailIgnoreCase(email)) {
            userRepository.save(new User("Municipal Admin", email, passwordEncoder.encode(password), Role.ROLE_ADMIN, null));
        }
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", password
                ))))
            .andExpect(status().isOk())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void endToEndComplaintUploadRoutingRbacAndLifecycle() throws Exception {
        String citizenToken = registerAndGetToken("Ananya Verma", "ananya@example.com", "StrongPass123!");
        String otherCitizenToken = registerAndGetToken("Vikram Singh", "vikram@example.com", "StrongPass123!");
        String adminToken = ensureAdminAndGetToken("admin@civicconnect.test", "AdminStrong123!");

        // Citizen creates complaint with PNG image and Leaflet coordinates
        MockMultipartFile image = new MockMultipartFile("images", "pothole.png", "image/png", VALID_PNG);
        MvcResult createResult = mockMvc.perform(multipart("/api/complaints")
                .file(image)
                .param("title", "Large pothole near MG Road metro")
                .param("description", "Two-wheelers are swerving dangerously during evening rush hour.")
                .param("category", "ROAD_POTHOLE")
                .param("latitude", "12.9756000")
                .param("longitude", "77.6066000")
                .param("address", "MG Road Metro Gate 2, Bengaluru")
                .header("Authorization", "Bearer " + citizenToken))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.ticketId").isNotEmpty())
            .andExpect(jsonPath("$.status").value("SUBMITTED"))
            .andExpect(jsonPath("$.category").value("ROAD_POTHOLE"))
            .andExpect(jsonPath("$.department.slug").value("roads"))
            .andExpect(jsonPath("$.images.length()").value(1))
            .andExpect(jsonPath("$.statusHistory.length()").value(1))
            .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long complaintId = created.get("id").asLong();
        String imageUrl = created.get("images").get(0).get("url").asText();

        // Uploaded image is served safely with nosniff
        mockMvc.perform(get(imageUrl))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Content-Type-Options", "nosniff"))
            .andExpect(header().string("Content-Type", "image/png"));

        // Citizen sees own complaint in /mine and own stats in /mine/stats
        mockMvc.perform(get("/api/complaints/mine")
                .header("Authorization", "Bearer " + citizenToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.items[0].id").value(complaintId));

        mockMvc.perform(get("/api/complaints/mine/stats")
                .header("Authorization", "Bearer " + citizenToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(1))
            .andExpect(jsonPath("$.pending").value(1))
            .andExpect(jsonPath("$.resolved").value(0));

        // Another citizen cannot view someone else's complaint
        mockMvc.perform(get("/api/complaints/" + complaintId)
                .header("Authorization", "Bearer " + otherCitizenToken))
            .andExpect(status().isNotFound());

        // Citizen cannot access admin queue, stats, status update, or department reassignment
        mockMvc.perform(get("/api/complaints")
                .header("Authorization", "Bearer " + citizenToken))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/complaints/stats")
                .header("Authorization", "Bearer " + citizenToken))
            .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/complaints/" + complaintId + "/status")
                .header("Authorization", "Bearer " + citizenToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("status", "UNDER_REVIEW"))))
            .andExpect(status().isForbidden());

        // Admin filters queue and views stats
        mockMvc.perform(get("/api/complaints")
                .param("category", "ROAD_POTHOLE")
                .param("status", "SUBMITTED")
                .param("search", "metro")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1));

        // Admin reassigns department and logs history
        JsonNode departments = objectMapper.readTree(
            mockMvc.perform(get("/api/departments")).andReturn().getResponse().getContentAsString()
        );
        long drainageId = -1;
        for (JsonNode d : departments) {
            if ("drainage".equals(d.get("slug").asText())) {
                drainageId = d.get("id").asLong();
            }
        }
        assertThat(drainageId).isPositive();

        mockMvc.perform(patch("/api/complaints/" + complaintId + "/department")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "departmentId", drainageId,
                    "note", "Also blocking storm drain"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.department.slug").value("drainage"))
            .andExpect(jsonPath("$.statusHistory.length()").value(2));

        // Rejecting without a note returns 400
        mockMvc.perform(patch("/api/complaints/" + complaintId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("status", "REJECTED", "note", ""))))
            .andExpect(status().isBadRequest());

        // Admin transitions SUBMITTED -> UNDER_REVIEW -> IN_PROGRESS -> RESOLVED
        mockMvc.perform(patch("/api/complaints/" + complaintId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "status", "UNDER_REVIEW",
                    "note", "Assigned to ward engineer for inspection"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UNDER_REVIEW"))
            .andExpect(jsonPath("$.statusHistory.length()").value(3));

        mockMvc.perform(patch("/api/complaints/" + complaintId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "status", "IN_PROGRESS",
                    "note", "Patch crew dispatched"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        MvcResult resolvedResult = mockMvc.perform(patch("/api/complaints/" + complaintId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "status", "RESOLVED",
                    "note", "Pothole filled and compacted"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RESOLVED"))
            .andExpect(jsonPath("$.resolvedAt").isNotEmpty())
            .andExpect(jsonPath("$.statusHistory.length()").value(5))
            .andReturn();

        JsonNode resolved = objectMapper.readTree(resolvedResult.getResponse().getContentAsString());
        assertThat(resolved.get("statusHistory").get(0).get("toStatus").asText()).isEqualTo("RESOLVED");
        assertThat(resolved.get("statusHistory").get(0).get("fromStatus").asText()).isEqualTo("IN_PROGRESS");

        // Invalid transition from terminal RESOLVED returns 409
        mockMvc.perform(patch("/api/complaints/" + complaintId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("status", "SUBMITTED"))))
            .andExpect(status().isConflict());

        // Stats reflect resolved complaint
        mockMvc.perform(get("/api/complaints/stats")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(1))
            .andExpect(jsonPath("$.byStatus.RESOLVED").value(1))
            .andExpect(jsonPath("$.byCategory.ROAD_POTHOLE").value(1))
            .andExpect(jsonPath("$.avgResolutionHours").isNumber());
    }
}
