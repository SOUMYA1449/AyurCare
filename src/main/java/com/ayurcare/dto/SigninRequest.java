package com.ayurcare.dto;

import jakarta.validation.constraints.*;

public record SigninRequest(@NotBlank @Email String email, @NotBlank String password) {
}
