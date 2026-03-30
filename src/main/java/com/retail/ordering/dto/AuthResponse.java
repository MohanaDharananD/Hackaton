package com.retail.ordering.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO returned after a successful login or registration.
 *
 * <p>Carries the JWT access token together with basic user metadata
 * so the client can bootstrap its session without an extra round-trip.</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    private String token;
    private String tokenType;
    private String userId;
    private String email;
    private String fullName;
    private String role;
    private long expiresIn; // milliseconds
}
