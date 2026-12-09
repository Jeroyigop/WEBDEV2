package com.corales.webdev2;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateOwnerRequest(
        @NotBlank(message = "Owner name is required.")
        @Size(max = 100, message = "Owner name must be at most 100 characters.")
        String fullName,
        @NotBlank(message = "Email is required.")
        @Email(message = "Email must be valid.")
        @Size(max = 254, message = "Email must be at most 254 characters.")
        String email,
        @Size(max = 30, message = "Phone must be at most 30 characters.")
        String phone) {
}
