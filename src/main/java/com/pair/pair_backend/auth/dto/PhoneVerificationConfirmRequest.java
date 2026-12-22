package com.pair.pair_backend.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record PhoneVerificationConfirmRequest(@NotBlank @Pattern(regexp = "[0-9]{6}") String code) {}
