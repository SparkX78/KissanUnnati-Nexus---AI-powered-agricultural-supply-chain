package com.kisanunnati.api.service;

public interface EmailVerificationSender {
    void send(String email, String firstName, String code);
}
