package com.pair.pair_backend.auth.dto;

import com.pair.pair_backend.auth.entity.User.UserGender;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SignupRequest {
    @NotBlank
    @Pattern(regexp = "[a-z][a-z0-9_]{4,19}")
    private String loginId;

    @NotBlank
    @Pattern(regexp = "(?!.*[\\s\\p{Z}\\p{javaWhitespace}])"
            + "(?:(?=.*[a-zA-Z])(?=.*\\d)|(?=.*[a-zA-Z])(?=.*[\\W_])|(?=.*\\d)(?=.*[\\W_]))"
            + "[a-zA-Z\\d\\W_]{8,64}")
    private String password;

    @NotBlank
    @Size(min = 2, max = 30)
    private String name;

    @NotNull
    @PastOrPresent
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "uuuu-MM-dd", lenient = OptBoolean.FALSE)
    private LocalDate birthDate;

    @NotNull
    private UserGender gender;

    @NotBlank
    @Email
    @Size(max = 254)
    private String email;

    @NotBlank
    @Pattern(regexp = "010[0-9]{8}")
    private String phone;

    @NotBlank
    private String phoneVerificationToken;
}
