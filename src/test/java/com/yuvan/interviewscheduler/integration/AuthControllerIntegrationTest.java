package com.yuvan.interviewscheduler.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yuvan.interviewscheduler.dto.auth.LoginRequest;
import com.yuvan.interviewscheduler.dto.auth.RegisterRequest;
import com.yuvan.interviewscheduler.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end test through the real Spring context (H2 in-memory DB, real Spring Security
 * filter chain, real JWT generation) rather than mocks. Proves that registration, login,
 * and the JWT-gated endpoints actually work together, not just in isolation.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void register_thenLogin_returnsValidAccessToken() throws Exception {
        RegisterRequest registerRequest = new RegisterRequest(
                "Priya HR", "priya.integration@company.com", "SecurePass123", Role.HR);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.role").value("HR"));

        LoginRequest loginRequest = new LoginRequest("priya.integration@company.com", "SecurePass123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.email").value("priya.integration@company.com"));
    }

    @Test
    void register_rejectsDuplicateEmail_with409() throws Exception {
        RegisterRequest registerRequest = new RegisterRequest(
                "Duplicate User", "duplicate@company.com", "SecurePass123", Role.HR);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "An account with email 'duplicate@company.com' already exists"));
    }

    @Test
    void login_rejectsWrongPassword_with401() throws Exception {
        RegisterRequest registerRequest = new RegisterRequest(
                "Wrong Pass User", "wrongpass@company.com", "SecurePass123", Role.HR);
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated());

        LoginRequest loginRequest = new LoginRequest("wrongpass@company.com", "TotallyWrongPassword");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_rejectsRequestWithNoToken() throws Exception {
        mockMvc.perform(get("/api/candidates"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_rejectsMalformedToken() throws Exception {
        mockMvc.perform(get("/api/candidates")
                        .header("Authorization", "Bearer not.a.real.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registerValidation_rejectsWeakPassword() throws Exception {
        RegisterRequest badRequest = new RegisterRequest(
                "Test User", "shortpass@company.com", "short", Role.HR); // < 8 chars

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password", notNullValue()));
    }
}
