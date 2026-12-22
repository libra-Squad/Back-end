package com.pair.pair_backend.auth.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;


@Entity
@Table(name = "users", uniqueConstraints = {
        @UniqueConstraint(name = User.LOGIN_ID_UNIQUE, columnNames = "login_id"),
        @UniqueConstraint(name = User.EMAIL_UNIQUE, columnNames = "email"),
        @UniqueConstraint(name = User.PHONE_UNIQUE, columnNames = "phone")
})
@Getter
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

    public enum UserRole {
        PERSONAL, COMPANY
    }

    public enum UserGender {
        MALE, FEMALE
    }

    @Id
    @Column(name = "user_id", nullable = false, length = 64)
    private String userId;

    @OneToMany(mappedBy = "userId")
    private List<PhoneVerification> phoneVerifications = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id")
    private Company companyId;

    @Column(name = "login_id", nullable = false, length = 20)
    private String loginId;

    @Column(nullable = false, length = 255)
    private String passwordHash;

    @Column(nullable = false, length = 30)
    private String name;

    @Column(nullable = false)
    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserGender gender;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 11)
    private String phone;

    @CreatedDate
    @Column(updatable = false, nullable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public static User createPersonal(
            String loginId,
            String passwordHash,
            String name,
            LocalDate birthDate,
            UserGender gender,
            String email,
            String phone
    ) {
        User user = new User();
        user.role = UserRole.PERSONAL;
        user.loginId = loginId;
        user.passwordHash = passwordHash;
        user.name = name;
        user.birthDate = birthDate;
        user.gender = gender;
        user.email = email;
        user.phone = phone;
        return user;
    }

    public static final String LOGIN_ID_UNIQUE = "uk_users_login_id";
    public static final String EMAIL_UNIQUE = "uk_users_email";
    public static final String PHONE_UNIQUE = "uk_users_phone";

    @PrePersist
    private void generateUserId() {
        if (userId == null) {
            userId = "usr_" + UUID.randomUUID();
        }
    }

}
