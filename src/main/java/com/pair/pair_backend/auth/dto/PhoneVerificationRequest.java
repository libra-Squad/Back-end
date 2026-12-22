package com.pair.pair_backend.auth.dto;

import com.pair.pair_backend.auth.entity.PhoneVerification.Purpose;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class PhoneVerificationRequest {
    private String phone;

    @NotNull
    private Purpose purpose;

    @Size(max = 64)
    private String previousVerificationId;


}
