package com.agrilink.auth.controller;

import com.agrilink.auth.config.TestSecurityConfig;
import com.agrilink.auth.dto.AuthResponse;
import com.agrilink.auth.dto.LoginRequest;
import com.agrilink.auth.dto.RegisterRequest;
import com.agrilink.auth.model.User;
import com.agrilink.auth.service.AuthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Slice test — loads only the web layer.
 * AuthService is mocked so no MongoDB or JWT infrastructure needed.
 * TestSecurityConfig disables CSRF so POST requests work without a token.
 */
@WebFluxTest(AuthController.class)
@Import(TestSecurityConfig.class)
class AuthControllerTest {

    @Autowired WebTestClient webClient;
    @MockBean  AuthService   authService;

    private final AuthResponse mockResponse = AuthResponse.builder()
            .token("mock-jwt-token")
            .id("user-123")
            .fullName("John Farmer")
            .email("john@farm.com")
            .role(User.Role.FARMER)
            .build();

    @Test
    @DisplayName("POST /api/auth/register — 201 with token")
    void register_returns201() {
        when(authService.register(any(RegisterRequest.class)))
                .thenReturn(Mono.just(mockResponse));

        webClient.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "fullName": "John Farmer",
                          "email": "john@farm.com",
                          "password": "secret123",
                          "role": "FARMER"
                        }
                        """)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.token").isEqualTo("mock-jwt-token")
                .jsonPath("$.role").isEqualTo("FARMER")
                .jsonPath("$.email").isEqualTo("john@farm.com");
    }

    @Test
    @DisplayName("POST /api/auth/login — 200 with token")
    void login_returns200() {
        when(authService.login(any(LoginRequest.class)))
                .thenReturn(Mono.just(mockResponse));

        webClient.post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        { "email": "john@farm.com", "password": "secret123" }
                        """)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.token").isEqualTo("mock-jwt-token");
    }

    @Test
    @DisplayName("POST /api/auth/register — 400 when email missing")
    void register_missingEmail_returns400() {
        webClient.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        { "fullName": "John", "password": "secret123", "role": "FARMER" }
                        """)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("POST /api/auth/register — 400 when password too short")
    void register_shortPassword_returns400() {
        webClient.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        { "fullName": "John", "email": "j@farm.com", "password": "123", "role": "FARMER" }
                        """)
                .exchange()
                .expectStatus().isBadRequest();
    }
}
