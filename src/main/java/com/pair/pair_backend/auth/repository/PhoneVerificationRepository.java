package com.pair.pair_backend.auth.repository;

import com.pair.pair_backend.auth.entity.PhoneVerification;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PhoneVerificationRepository
        extends JpaRepository<PhoneVerification, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select verification
        from PhoneVerification verification
        where verification.verificationId = :verificationId
    """)
    Optional<PhoneVerification> findByIdForUpdate(
            @Param("verificationId") String verificationId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select verification
        from PhoneVerification verification
        where verification.tokenHash = :tokenHash
    """)
    Optional<PhoneVerification> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );
}