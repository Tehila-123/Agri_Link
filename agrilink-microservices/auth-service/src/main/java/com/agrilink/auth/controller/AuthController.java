package com.agrilink.auth.controller;

import com.agrilink.auth.dto.AuthResponse;
import com.agrilink.auth.dto.LoginRequest;
import com.agrilink.auth.dto.RegisterRequest;
import com.agrilink.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Register, login and validate JWT tokens")
public class AuthController {

    private final AuthService authService;

    @Operation(
        summary = "Register a new user",
        description = "Creates a new FARMER or BUYER account and returns a JWT token"
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "User created successfully",
            content = @Content(schema = @Schema(implementation = AuthResponse.class))),
        @ApiResponse(responseCode = "400", description = "Validation error — missing fields or weak password"),
        @ApiResponse(responseCode = "409", description = "Email already registered")
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        required = true,
        content = @Content(examples = {
            @ExampleObject(name = "Register Farmer", value = """
                {
                  "fullName": "Jane Farmer",
                  "email": "jane@farm.com",
                  "password": "farmer123",
                  "role": "FARMER",
                  "phone": "+254-700-111222",
                  "location": "Nairobi, Kenya"
                }
                """),
            @ExampleObject(name = "Register Buyer", value = """
                {
                  "fullName": "Bob Buyer",
                  "email": "bob@buyer.com",
                  "password": "buyer123",
                  "role": "BUYER",
                  "location": "Mombasa, Kenya"
                }
                """)
        })
    )
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @Operation(
        summary = "Login",
        description = "Authenticate with email and password. Returns a JWT token valid for 24 hours."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Login successful",
            content = @Content(schema = @Schema(implementation = AuthResponse.class))),
        @ApiResponse(responseCode = "401", description = "Invalid email or password")
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        required = true,
        content = @Content(examples = {
            @ExampleObject(name = "Farmer Login", value = """
                { "email": "jane@farm.com", "password": "farmer123" }
                """),
            @ExampleObject(name = "Buyer Login", value = """
                { "email": "bob@buyer.com", "password": "buyer123" }
                """)
        })
    )
    @PostMapping("/login")
    public Mono<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @Operation(
        summary = "Get user by ID",
        description = "Internal endpoint — called by the gateway to validate tokens. Returns user profile.",
        security = @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "Bearer")
    )
    @ApiResponse(responseCode = "200", description = "User found")
    @ApiResponse(responseCode = "404", description = "User not found")
    @GetMapping("/validate")
    public Mono<AuthResponse> validate(@RequestHeader("X-User-Id") String userId) {
        return authService.getUserById(userId);
    }
}
