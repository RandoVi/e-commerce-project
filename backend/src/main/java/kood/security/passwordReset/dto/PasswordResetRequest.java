package kood.security.passwordReset.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;

public record PasswordResetRequest(
        @NotBlank(message = "Email is required") @Email(message = "Email should be valid") String email) {
}
