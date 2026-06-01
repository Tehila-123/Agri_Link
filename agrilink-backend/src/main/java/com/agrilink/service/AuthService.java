package com.agrilink.service;

import com.agrilink.dto.AuthResponse;
import com.agrilink.dto.LoginRequest;
import com.agrilink.dto.RegisterRequest;
import com.agrilink.model.User;
import com.agrilink.repository.UserRepository;
import com.agrilink.security.JwtUtil;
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

    public Mono<AuthResponse> register(RegisterRequest request) {
        return userRepository.existsByEmail(request.getEmail())
                .flatMap(exists -> {
                    if (exists) {
                        return Mono.error(new RuntimeException("Email already registered"));
                    }
                    User user = User.builder()
                            .fullName(request.getFullName())
                            .email(request.getEmail())
                            .password(passwordEncoder.encode(request.getPassword()))
                            .role(request.getRole())
                            .phone(request.getPhone())
                            .location(request.getLocation())
                            .build();
                    return userRepository.save(user);
                })
                .map(user -> {
                    String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole().name());
                    return AuthResponse.builder()
                            .token(token)
                            .id(user.getId())
                            .fullName(user.getFullName())
                            .email(user.getEmail())
                            .role(user.getRole())
                            .build();
                });
    }

    public Mono<AuthResponse> login(LoginRequest request) {
        return userRepository.findByEmail(request.getEmail())
                .switchIfEmpty(Mono.error(new RuntimeException("Invalid credentials")))
                .flatMap(user -> {
                    if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
                        return Mono.error(new RuntimeException("Invalid credentials"));
                    }
                    String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole().name());
                    return Mono.just(AuthResponse.builder()
                            .token(token)
                            .id(user.getId())
                            .fullName(user.getFullName())
                            .email(user.getEmail())
                            .role(user.getRole())
                            .build());
                });
    }
}
