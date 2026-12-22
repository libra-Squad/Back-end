package com.pair.pair_backend.auth.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.time.Instant;
import java.time.ZoneId;

@Getter
@Builder
public class PhoneVerificationResponse {
    private DataDto data;

    @Getter
    @Builder
    public static class DataDto {
        private String verificationId;
        private Instant expiresAt;
        private Instant resendAvailableAt;
    }

    public static PhoneVerificationResponse from(String verificationId, LocalDateTime expiresAt, LocalDateTime resendAvailableAt) {
        DataDto data = DataDto.builder()
                .verificationId(verificationId)
                .expiresAt(expiresAt.atZone(ZoneId.systemDefault()).toInstant())
                .resendAvailableAt(resendAvailableAt.atZone(ZoneId.systemDefault()).toInstant())
                .build();

        return PhoneVerificationResponse.builder()
                .data(data)
                .build();
    }
}
