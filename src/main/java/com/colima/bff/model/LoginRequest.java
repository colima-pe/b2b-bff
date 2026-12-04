package com.colima.bff.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Email @Size(max = 120) String email,
        @NotBlank @Size(max = 72) String password) {

    // Keeps the password out of logs
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + "]";
    }
}
