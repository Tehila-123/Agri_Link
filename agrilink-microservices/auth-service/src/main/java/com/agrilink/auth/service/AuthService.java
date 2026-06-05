package com.agrilink.auth.service;

import com.agrilink.auth.dto.*;
import com.agrilink.auth.model.User;
import com.agrilink.auth.repository.UserRepository;
import com.agrilink.auth.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public Mono<AuthResponse> register(RegisterRequest req) {
        return userRepository.existsByEmail(req.getEmail())
                .flatMap(exists -> {
                    if (exists) return Mono.error(new RuntimeException("Email already registered"));
                    User user = User.builder()
                            .fullName(req.getFullName()).email(req.getEmail())
                            .password(passwordEncoder.encode(req.getPassword()))
                            .role(req.getRole()).phone(req.getPhone()).location(req.getLocation())
                            .build();
                    return userRepository.save(user);
                })
                .map(this::toResponse);
    }

    public Mono<AuthResponse> login(LoginRequest req) {
        return userRepository.findByEmail(req.getEmail())
                .switchIfEmpty(Mono.error(new RuntimeException("Invalid credentials")))
                .flatMap(user -> {
                    if (!passwordEncoder.matches(req.getPassword(), user.getPassword()))
                        return Mono.error(new RuntimeException("Invalid credentials"));
                    return Mono.just(toResponse(user));
                });
    }

    public Mono<AuthResponse> getUserById(String userId) {
        return userRepository.findById(userId)
                .switchIfEmpty(Mono.error(new RuntimeException("User not found")))
                .map(this::toResponse);
    }

    private AuthResponse toResponse(User user) {
        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole().name());
        return AuthResponse.builder()
                .token(token).id(user.getId())
                .fullName(user.getFullName()).email(user.getEmail()).role(user.getRole())
                .build();
    }
}
