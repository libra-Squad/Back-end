package com.pair.pair_backend.auth.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EntityListeners(AuditingEntityListener.class)
@Table(name = "phone_verifications")
public class PhoneVerification {
    public enum Purpose {
        SIGN_UP, ACCOUNT_CHANGE
    }

    @Id
    @Column(nullable = false, unique = true, length = 64)
    private String verificationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = true)
    private User userId;

    @Column(nullable = false, length = 11)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Purpose purpose;

    @Column(nullable = false)
    private String otpHash;

    @Column(nullable = false, columnDefinition = "DATETIME(6)")
    private LocalDateTime otpExpiresAt;

    @Column(nullable = false, columnDefinition = "TINYINT UNSIGNED")
    private Integer attemptCount;

    @Column(columnDefinition = "DATETIME(6)")
    private LocalDateTime blockedUntil;

    @Column(nullable = false, columnDefinition = "DATETIME(6)")
    private LocalDateTime lastSentAt;


    @Column(unique = true, length = 64, columnDefinition = "CHAR(64)")
    private String tokenHash;

    @Column(columnDefinition = "DATETIME(6)")
    private LocalDateTime tokenExpiresAt;

    @Column(columnDefinition = "DATETIME(6)")
    private LocalDateTime consumedAt;

    @Column(nullable = false, updatable = false, columnDefinition = "DATETIME(6)")
    private LocalDateTime createdAt;

    public void recordAttemptFailed(LocalDateTime now) {
        attemptCount++;

        if (attemptCount >= 5) {
            blockedUntil = now.plusMinutes(10);
        }
    }

    public boolean isOtpExpired(LocalDateTime now) {
        return !otpExpiresAt.isAfter(now);
    }

    public void consume(LocalDateTime now) {
        consumedAt = now;
    }

    public LocalDateTime confirm(String hash, LocalDateTime now) {
        tokenHash = hash;
        tokenExpiresAt = now.plusMinutes(10);
        return tokenExpiresAt;
    }

    public void invalidateCurrentTokens(LocalDateTime now) {
        consumedAt = now;
        tokenExpiresAt = now;
    }

    public static PhoneVerification create(User user, String phone, Purpose purpose, String otpHash, LocalDateTime now) {
        PhoneVerification verification = new PhoneVerification();

        verification.verificationId = "pv_" + UUID.randomUUID();
        verification.userId = user;
        verification.phone = phone;
        verification.purpose = purpose;
        verification.otpHash = otpHash;
        verification.otpExpiresAt = now.plusMinutes(3);
        verification.attemptCount = 0;
        verification.lastSentAt = now;
        verification.createdAt = now;

        return verification;
    }

    public void resend(
            String newOtpHash,
            LocalDateTime now
    ) {
        this.otpHash = newOtpHash;
        this.otpExpiresAt = now.plusMinutes(3);
        this.attemptCount = 0;
        this.blockedUntil = null;
        this.lastSentAt = now;

        this.tokenHash = null;
        this.tokenExpiresAt = null;
        this.consumedAt = null;
    }
}
