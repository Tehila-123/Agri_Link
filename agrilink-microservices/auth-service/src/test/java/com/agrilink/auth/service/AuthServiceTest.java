package com.agrilink.auth.service;

import com.agrilink.auth.dto.LoginRequest;
import com.agrilink.auth.dto.RegisterRequest;
import com.agrilink.auth.model.User;
import com.agrilink.auth.repository.UserRepository;
import com.agrilink.auth.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository  userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil         jwtUtil;

    @InjectMocks private AuthService authService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = User.builder()
                .id("user-123")
                .fullName("John Farmer")
                .email("john@farm.com")
                .password("$2a$10$hashedPassword")
                .role(User.Role.FARMER)
                .build();
    }

    // ── REGISTER ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("register: success — new email creates user and returns token")
    void register_success() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("John Farmer");
        req.setEmail("john@farm.com");
        req.setPassword("secret123");
        req.setRole(User.Role.FARMER);

        when(userRepository.existsByEmail("john@farm.com")).thenReturn(Mono.just(false));
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$10$hashedPassword");
        when(userRepository.save(any(User.class))).thenReturn(Mono.just(sampleUser));
        when(jwtUtil.generateToken("user-123", "john@farm.com", "FARMER")).thenReturn("jwt-token-abc");

        StepVerifier.create(authService.register(req))
                .assertNext(response -> {
                    assertThat(response.getToken()).isEqualTo("jwt-token-abc");
                    assertThat(response.getId()).isEqualTo("user-123");
                    assertThat(response.getFullName()).isEqualTo("John Farmer");
                    assertThat(response.getEmail()).isEqualTo("john@farm.com");
                    assertThat(response.getRole()).isEqualTo(User.Role.FARMER);
                })
                .verifyComplete();

        verify(userRepository).existsByEmail("john@farm.com");
        verify(userRepository).save(any(User.class));
        verify(passwordEncoder).encode("secret123");
    }

    @Test
    @DisplayName("register: duplicate email returns error")
    void register_duplicateEmail_returnsError() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("john@farm.com");
        req.setPassword("secret123");
        req.setRole(User.Role.FARMER);
        req.setFullName("John");

        when(userRepository.existsByEmail("john@farm.com")).thenReturn(Mono.just(true));

        StepVerifier.create(authService.register(req))
                .expectErrorMatches(ex ->
                        ex instanceof RuntimeException &&
                        ex.getMessage().equals("Email already registered"))
                .verify();

        verify(userRepository, never()).save(any());
    }

    // ── LOGIN ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("login: correct credentials return JWT")
    void login_success() {
        LoginRequest req = new LoginRequest();
        req.setEmail("john@farm.com");
        req.setPassword("secret123");

        when(userRepository.findByEmail("john@farm.com")).thenReturn(Mono.just(sampleUser));
        when(passwordEncoder.matches("secret123", sampleUser.getPassword())).thenReturn(true);
        when(jwtUtil.generateToken("user-123", "john@farm.com", "FARMER")).thenReturn("jwt-token-abc");

        StepVerifier.create(authService.login(req))
                .assertNext(response -> {
                    assertThat(response.getToken()).isEqualTo("jwt-token-abc");
                    assertThat(response.getRole()).isEqualTo(User.Role.FARMER);
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("login: wrong password returns error")
    void login_wrongPassword_returnsError() {
        LoginRequest req = new LoginRequest();
        req.setEmail("john@farm.com");
        req.setPassword("wrongpassword");

        when(userRepository.findByEmail("john@farm.com")).thenReturn(Mono.just(sampleUser));
        when(passwordEncoder.matches("wrongpassword", sampleUser.getPassword())).thenReturn(false);

        StepVerifier.create(authService.login(req))
                .expectErrorMatches(ex ->
                        ex instanceof RuntimeException &&
                        ex.getMessage().equals("Invalid credentials"))
                .verify();
    }

    @Test
    @DisplayName("login: unknown email returns error")
    void login_unknownEmail_returnsError() {
        LoginRequest req = new LoginRequest();
        req.setEmail("unknown@example.com");
        req.setPassword("any");

        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Mono.empty());

        StepVerifier.create(authService.login(req))
                .expectErrorMatches(ex ->
                        ex instanceof RuntimeException &&
                        ex.getMessage().equals("Invalid credentials"))
                .verify();
    }

    // ── GET USER ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("getUserById: existing user returns response")
    void getUserById_found() {
        when(userRepository.findById("user-123")).thenReturn(Mono.just(sampleUser));
        when(jwtUtil.generateToken(anyString(), anyString(), anyString())).thenReturn("token");

        StepVerifier.create(authService.getUserById("user-123"))
                .assertNext(r -> assertThat(r.getId()).isEqualTo("user-123"))
                .verifyComplete();
    }

    @Test
    @DisplayName("getUserById: missing user returns error")
    void getUserById_notFound() {
        when(userRepository.findById("bad-id")).thenReturn(Mono.empty());

        StepVerifier.create(authService.getUserById("bad-id"))
                .expectErrorMessage("User not found")
                .verify();
    }
}
