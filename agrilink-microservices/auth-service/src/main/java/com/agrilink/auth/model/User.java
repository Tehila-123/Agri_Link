package com.agrilink.auth.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
@Document(collection = "users")
public class User {
    @Id private String id;
    private String fullName;
    @Indexed(unique = true) private String email;
    private String password;
    private Role role;
    private String phone;
    private String location;
    @Builder.Default private Instant createdAt = Instant.now();

    public enum Role { FARMER, BUYER }
}
