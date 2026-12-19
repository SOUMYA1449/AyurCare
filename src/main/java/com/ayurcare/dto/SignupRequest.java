package com.ayurcare.dto;

import jakarta.validation.constraints.*;

public record SignupRequest(@NotBlank @Size(max = 100) String fullName, @NotBlank @Email @Size(max = 160) String email,
		@NotBlank @Pattern(regexp = "^[0-9+() -]{8,20}$") String phone,
		@NotBlank @Size(min = 8, max = 72) String password) {
}
