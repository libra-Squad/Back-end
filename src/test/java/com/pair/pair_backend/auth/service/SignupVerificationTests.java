package com.pair.pair_backend.auth.service;

import com.pair.pair_backend.auth.dto.SignupRequest;
import com.pair.pair_backend.auth.entity.PhoneVerification;
import com.pair.pair_backend.auth.entity.User;
import com.pair.pair_backend.auth.repository.AuthSessionRepository;
import com.pair.pair_backend.auth.repository.PhoneVerificationRepository;
import com.pair.pair_backend.auth.repository.RefreshTokenRepository;
import com.pair.pair_backend.auth.repository.UserRepository;
import com.pair.pair_backend.global.exception.BusinessException;
import com.pair.pair_backend.global.exception.ErrorCode;
import com.pair.pair_backend.global.security.JwtTokenProvider;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SignupVerificationTests {
    private static final String PHONE = "01012345678";
    private static final String CODE = "381042";
    private final PhoneVerificationRepository verifications = mock(PhoneVerificationRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder passwords = new BCryptPasswordEncoder(4);
    private final AuthService auth = new AuthService(users, mock(AuthSessionRepository.class),
            mock(RefreshTokenRepository.class), passwords, mock(JwtTokenProvider.class),
            mock(AuthRateLimitService.class), mock(EntityManagerFactory.class), verifications);
    private final PhoneVerificationService phones = new PhoneVerificationService(verifications, passwords,
            new StaticListableBeanFactory().getBeanProvider(SmsSender.class), mock(StringRedisTemplate.class), users);

    @Test
    void confirmedTokenCanCreateOnePersonalAccount() {
        PhoneVerification verification = verification(LocalDateTime.now());
        var confirmed = phones.confirm(verification.getVerificationId(), CODE, null);
        String token = confirmed.data().phoneVerificationToken();
        assertEquals(TokenHash.sha256(token), verification.getTokenHash());

        when(verifications.findByTokenHashForUpdate(TokenHash.sha256(token))).thenReturn(Optional.of(verification));
        when(users.saveAndFlush(any(User.class))).thenAnswer(call -> {
            User user = call.getArgument(0);
            assertEquals("Dev@example.com", user.getEmail());
            assertTrue(passwords.matches("SamplePass!23", user.getPasswordHash()));
            ReflectionTestUtils.setField(user, "userId", "usr_test");
            ReflectionTestUtils.setField(user, "createdAt", LocalDateTime.now());
            return user;
        });

        assertEquals(User.UserRole.PERSONAL, auth.signup(request(token), "127.0.0.1").data().role());
        assertNotNull(verification.getConsumedAt());
        assertEquals(ErrorCode.PHONE_VERIFICATION_TOKEN_EXPIRED,
                assertThrows(BusinessException.class, () -> auth.signup(request(token), "127.0.0.1")).getErrorCode());
        verify(users, times(1)).saveAndFlush(any(User.class));
    }

    @Test
    void expiredTokenCannotCreateAnAccount() {
        LocalDateTime now = LocalDateTime.now();
        PhoneVerification verification = verification(now.minusMinutes(11));
        String token = "expired-completion-token";
        verification.confirm(TokenHash.sha256(token), now.minusMinutes(11));
        when(verifications.findByTokenHashForUpdate(TokenHash.sha256(token))).thenReturn(Optional.of(verification));

        assertEquals(ErrorCode.PHONE_VERIFICATION_TOKEN_EXPIRED,
                assertThrows(BusinessException.class, () -> auth.signup(request(token), "127.0.0.1")).getErrorCode());
        assertNull(verification.getConsumedAt());
        verifyNoInteractions(users);
    }

    @Test
    void wrongCodeIncrementsAttemptsAndCorrectCodeIsConfirmedOnlyOnce() {
        PhoneVerification verification = verification(LocalDateTime.now());
        assertEquals(ErrorCode.VERIFICATION_CODE_INVALID, assertThrows(BusinessException.class,
                () -> phones.confirm(verification.getVerificationId(), "000000", null)).getErrorCode());
        assertEquals(1, verification.getAttemptCount());
        assertNull(verification.getTokenHash());

        phones.confirm(verification.getVerificationId(), CODE, null);
        assertEquals(ErrorCode.VERIFICATION_ALREADY_CONFIRMED, assertThrows(BusinessException.class,
                () -> phones.confirm(verification.getVerificationId(), CODE, null)).getErrorCode());
    }

    private PhoneVerification verification(LocalDateTime now) {
        PhoneVerification verification = PhoneVerification.create(null, PHONE, PhoneVerification.Purpose.SIGN_UP,
                passwords.encode(CODE), now);
        when(verifications.findByIdForUpdate(verification.getVerificationId())).thenReturn(Optional.of(verification));
        return verification;
    }

    private SignupRequest request(String token) {
        return new SignupRequest("developer_01", "SamplePass!23", "김개발", LocalDate.of(2000, 7, 25),
                User.UserGender.MALE, "Dev@EXAMPLE.COM", PHONE, token);
    }
}
