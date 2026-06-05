package com.agrilink.auth.dto;

import com.agrilink.auth.model.User;
import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AuthResponse {
    private String token;
    private String id;
    private String fullName;
    private String email;
    private User.Role role;
}
