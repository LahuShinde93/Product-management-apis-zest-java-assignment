package com.zest.assignment.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zest.assignment.apis.request.LoginRequest;
import com.zest.assignment.apis.request.SignupRequest;
import com.zest.assignment.apis.request.TokenRefreshRequest;
import com.zest.assignment.apis.response.AuthResponse;
import com.zest.assignment.apis.response.TokenRefreshResponse;
import com.zest.assignment.dao.RefreshTokenRepository;
import com.zest.assignment.dao.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @BeforeEach
    void setUp() {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Integration Test: Complete Auth Flow (Signup -> Signin -> Refresh Token)")
    void testCompleteAuthLifecycle() throws Exception {
        // 1. Signup
        SignupRequest signupRequest = new SignupRequest();
        signupRequest.setUsername("integrationAdmin");
        signupRequest.setEmail("integration@example.com");
        signupRequest.setPassword("StrongPass123!");
        signupRequest.setRole("super_admin");

        mockMvc.perform(post("/api/v1/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(signupRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User registered successfully!"));

        // 2. Signin
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("integrationAdmin");
        loginRequest.setPassword("StrongPass123!");

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.username").value("integrationAdmin"))
                .andReturn();

        AuthResponse authResponse = objectMapper.readValue(loginResult.getResponse().getContentAsString(), AuthResponse.class);
        String refreshToken = authResponse.getRefreshToken();
        assertThat(refreshToken).isNotNull();

        // 3. Refresh Token
        TokenRefreshRequest refreshRequest = new TokenRefreshRequest();
        refreshRequest.setRefreshToken(refreshToken);

        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refreshtoken")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(refreshRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").value(refreshToken))
                .andReturn();

        TokenRefreshResponse refreshResponse = objectMapper.readValue(refreshResult.getResponse().getContentAsString(), TokenRefreshResponse.class);
        assertThat(refreshResponse.getAccessToken()).isNotEmpty();
    }

    @Test
    @DisplayName("Integration Test: Login with Invalid Password Returns 401")
    void testLogin_InvalidCredentials() throws Exception {
        // 1. Signup
        SignupRequest signupRequest = new SignupRequest();
        signupRequest.setUsername("user1");
        signupRequest.setEmail("user1@example.com");
        signupRequest.setPassword("correctPassword");
        signupRequest.setRole("user");

        mockMvc.perform(post("/api/v1/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(signupRequest)))
                .andExpect(status().isOk());

        // 2. Try Login with wrong password
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("user1");
        loginRequest.setPassword("wrongPassword");

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized());
    }
}
