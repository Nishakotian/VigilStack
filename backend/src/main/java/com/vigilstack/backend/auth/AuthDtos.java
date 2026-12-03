package com.vigilstack.backend.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Pattern(regexp = "\\+?[0-9 ()-]{7,24}") String mobileNumber,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank @Pattern(regexp = "EMPLOYEE|MANAGER") String role) {
    }

    public record LoginRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 72) String password,
            @NotBlank @Pattern(regexp = "EMPLOYEE|MANAGER") String role) {
    }

    public record AuthUser(Long id, String name, String email, String role) {
        public static AuthUser from(PortalPrincipal principal) {
            return new AuthUser(principal.id(), principal.name(), principal.email(), principal.role());
        }
    }

    public record RegistrationResponse(String message) {
    }
}
