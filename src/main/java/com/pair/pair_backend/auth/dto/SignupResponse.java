package com.pair.pair_backend.auth.dto;

import com.pair.pair_backend.auth.entity.User;
import com.pair.pair_backend.auth.entity.User.UserRole;

import java.time.Instant;
import java.time.ZoneId;

public record SignupResponse(Data data) {

    public static SignupResponse from(User user) {
        Instant createdAt = user.getCreatedAt()
                .atZone(ZoneId.systemDefault())
                .toInstant();

        return new SignupResponse(new Data(user.getUserId(), user.getRole(), createdAt));
    }

    public record Data(String userId, UserRole role, Instant createdAt) {}
}