package com.pair.pair_backend.auth.service;

public interface SmsSender {
    void sendVerificationCode(String phone, String code);
}
