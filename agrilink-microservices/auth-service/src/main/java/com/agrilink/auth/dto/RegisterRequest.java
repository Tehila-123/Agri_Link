package com.agrilink.auth.dto;

import com.agrilink.auth.model.User;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class RegisterRequest {
    @NotBlank private String fullName;
    @Email @NotBlank private String email;
    @NotBlank @Size(min = 6) private String password;
    @NotNull private User.Role role;
    private String phone;
    private String location;
}
