package com.pair.pair_backend.auth.dto;

import java.time.Instant;

public record PhoneVerificationConfirmResponse(Data data) {
    public record Data(String phoneVerificationToken, Instant expiresAt) {}
}
