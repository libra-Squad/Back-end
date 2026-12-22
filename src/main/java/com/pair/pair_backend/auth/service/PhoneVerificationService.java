package com.pair.pair_backend.auth.service;

import com.pair.pair_backend.auth.dto.PhoneVerificationConfirmResponse;
import com.pair.pair_backend.auth.dto.PhoneVerificationRequest;
import com.pair.pair_backend.auth.dto.PhoneVerificationResponse;
import com.pair.pair_backend.auth.entity.PhoneVerification;
import com.pair.pair_backend.auth.entity.PhoneVerification.Purpose;
import com.pair.pair_backend.auth.entity.User;
import com.pair.pair_backend.auth.repository.PhoneVerificationRepository;
import com.pair.pair_backend.auth.repository.UserRepository;
import com.pair.pair_backend.global.exception.BusinessException;
import com.pair.pair_backend.global.exception.ErrorCode;
import com.pair.pair_backend.global.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class PhoneVerificationService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("010[0-9]{8}");

    private final PhoneVerificationRepository phoneVerificationRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectProvider<SmsSender> smsSender;
    private final StringRedisTemplate redisTemplate;

    private final SecureRandom secureRandom = new SecureRandom();
    private final UserRepository userRepository;

    @Transactional
    public PhoneVerificationResponse issue(
            PhoneVerificationRequest request,
            CurrentUser currentUser,
            String ipAddress
    ) {
        String phone = request.getPhone();
        if (phone == null || !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BusinessException(ErrorCode.INVALID_PHONE);
        }
        Purpose purpose = request.getPurpose();
        User user = resolveOwner(purpose, currentUser);

        String previousId = request.getPreviousVerificationId();
        PhoneVerification verification = previousId == null ? null : findForUpdate(previousId);
        LocalDateTime now = LocalDateTime.now();
        if (verification != null) {
            if (!verification.getPhone().equals(phone)) {
                throw new BusinessException(ErrorCode.VERIFICATION_ID_MISMATCH);
            }

            if (verification.getPurpose() != purpose
                    || !Objects.equals(ownerId(verification.getUserId()), ownerId(user))) {
                throw new BusinessException(ErrorCode.VERIFICATION_OWNER_MISMATCH);
            }
            checkWait(verification.getBlockedUntil(), now);
            checkWait(verification.getLastSentAt().plusSeconds(60), now);
        }

        SmsSender sender = smsSender.getIfAvailable();
        if (sender == null) {
            throw new BusinessException(ErrorCode.SMS_DELIVERY_FAILED);
        }
        List<String> rateKeys = List.of(
                "auth:phone-verification:cooldown:" + phone,
                "auth:phone-verification:history:phone:" + phone,
                "auth:phone-verification:history:ip:" + ipAddress);
        String reservation = UUID.randomUUID().toString();
        reserveIssuance(rateKeys, reservation);

        String otp;
        try {
            otp = String.format(Locale.ROOT, "%06d", secureRandom.nextInt(1_000_000));
            String otpHash = passwordEncoder.encode(otp);
            LocalDateTime issuedAt = LocalDateTime.now();
            if (verification == null) {
                verification = PhoneVerification.create(user, phone, purpose, otpHash, issuedAt);
            } else {
                verification.resend(otpHash, issuedAt);
            }
            phoneVerificationRepository.saveAndFlush(verification);
        } catch (RuntimeException e) {
            releaseIssuance(rateKeys, reservation, e);
            throw e;
        }
        try {
            sender.sendVerificationCode(phone, otp);
        } catch (RuntimeException e) {
            releaseIssuance(rateKeys, reservation, e);
            throw new BusinessException(ErrorCode.SMS_DELIVERY_FAILED);
        }

        return PhoneVerificationResponse.from(
                verification.getVerificationId(),
                verification.getOtpExpiresAt(),
                verification.getLastSentAt().plusSeconds(60)
        );
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public PhoneVerificationConfirmResponse confirm(String verificationId, String code, CurrentUser currentUser) {
        PhoneVerification verification = findForUpdate(verificationId);
        User user = resolveOwner(verification.getPurpose(), currentUser);
        if (!Objects.equals(ownerId(verification.getUserId()), ownerId(user))) {
            throw new BusinessException(ErrorCode.VERIFICATION_OWNER_MISMATCH);
        }

        LocalDateTime now = LocalDateTime.now();
        checkWait(verification.getBlockedUntil(), now);
        if (verification.isOtpExpired(now)) {
            throw new BusinessException(ErrorCode.VERIFICATION_CODE_EXPIRED);
        }
        if (verification.getTokenHash() != null) {
            throw new BusinessException(ErrorCode.VERIFICATION_ALREADY_CONFIRMED);
        }
        if (!passwordEncoder.matches(code, verification.getOtpHash())) {
            verification.recordAttemptFailed(now);
            checkWait(verification.getBlockedUntil(), now);
            throw new BusinessException(ErrorCode.VERIFICATION_CODE_INVALID);
        }

        byte[] tokenBytes = new byte[32];
        secureRandom.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        LocalDateTime expiresAt = verification.confirm(TokenHash.sha256(token), now);
        return new PhoneVerificationConfirmResponse(new PhoneVerificationConfirmResponse.Data(
                token, expiresAt.atZone(ZoneId.systemDefault()).toInstant()));
    }

    private PhoneVerification findForUpdate(String verificationId) {
        if (verificationId == null || verificationId.isBlank() || verificationId.length() > 64) {
            throw new BusinessException(ErrorCode.VERIFICATION_ID_MISMATCH);
        }
        return phoneVerificationRepository.findByIdForUpdate(verificationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.VERIFICATION_ID_MISMATCH));
    }

    private User resolveOwner(Purpose purpose, CurrentUser currentUser) {
        if (purpose == Purpose.SIGN_UP) {
            if (currentUser != null) {
                throw new BusinessException(ErrorCode.VERIFICATION_OWNER_MISMATCH);
            }
            return null;
        }
        if (currentUser == null) {
            throw new BusinessException(ErrorCode.AUTH_REQUIRED);
        }
        return userRepository.findById(currentUser.userId())
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_REQUIRED));
    }

    private String ownerId(User user) {
        return user == null ? null : user.getUserId();
    }

    private void checkWait(LocalDateTime availableAt, LocalDateTime now) {
        if (availableAt != null && availableAt.isAfter(now)) {
            long milliseconds = Duration.between(now, availableAt).toMillis();
            throw new BusinessException(ErrorCode.VERIFICATION_RATE_LIMITED,
                    Math.max(1L, (milliseconds + 999) / 1000));
        }
    }

    private static final DefaultRedisScript<Long> TRY_ISSUE = new DefaultRedisScript<>("""
            local cooldown = redis.call('PTTL', KEYS[1])
            if cooldown >= 0 then
                return math.max(1, math.ceil(cooldown / 1000))
            end
            local time = redis.call('TIME')
            local now = tonumber(time[1]) * 1000 + math.floor(tonumber(time[2]) / 1000)
            local window = 3600000
            local wait = 0
            for i = 2, 3 do
                redis.call('ZREMRANGEBYSCORE', KEYS[i], '-inf', now - window)
                if redis.call('ZCARD', KEYS[i]) >= 10 then
                    local first = redis.call('ZRANGE', KEYS[i], 0, 0, 'WITHSCORES')
                    wait = math.max(wait, math.ceil((tonumber(first[2]) + window - now) / 1000))
                end
            end
            if wait > 0 then
                return wait
            end
            for i = 2, 3 do
                redis.call('ZADD', KEYS[i], now, ARGV[1])
                redis.call('PEXPIRE', KEYS[i], window)
            end
            redis.call('SET', KEYS[1], ARGV[1], 'EX', 60)
            return 0
        """, Long.class);

    private static final DefaultRedisScript<Long> RELEASE_ISSUANCE = new DefaultRedisScript<>("""
            if redis.call('GET', KEYS[1]) == ARGV[1] then
                redis.call('DEL', KEYS[1])
            end
            redis.call('ZREM', KEYS[2], ARGV[1])
            redis.call('ZREM', KEYS[3], ARGV[1])
            return 0
            """, Long.class);

    private void reserveIssuance(List<String> rateKeys, String reservation) {
        Long retryAfter = redisTemplate.execute(TRY_ISSUE, rateKeys, reservation);
        if (retryAfter == null) {
            throw new IllegalStateException("Redis did not return an issuance rate limit result");
        }
        if (retryAfter > 0) {
            throw new BusinessException(ErrorCode.VERIFICATION_RATE_LIMITED, retryAfter);
        }
    }

    private void releaseIssuance(List<String> rateKeys, String reservation, RuntimeException failure) {
        try {
            redisTemplate.execute(RELEASE_ISSUANCE, rateKeys, reservation);
        } catch (RuntimeException e) {
            failure.addSuppressed(e);
        }
    }
}
