package kood.eshop.messaging.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ContactRequest(
        @NotBlank(message = "Name is required") @Size(max = 120, message = "Name must be at most 120 characters") String name,

        @NotBlank(message = "Email is required") @Email(message = "Email must be valid") @Size(max = 255, message = "Email must be at most 255 characters") String email,

        @NotBlank(message = "Subject is required") @Size(max = 120, message = "Subject must be at most 120 characters") String subject,

        @NotBlank(message = "Message is required") @Size(min = 10, max = 5000, message = "Message must be between 10 and 5000 characters") String message) {
}
