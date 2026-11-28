package com.kisanunnati.api.service.impl;

import com.kisanunnati.api.service.EmailVerificationSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.email", name = "enabled", havingValue = "true")
public class SmtpEmailVerificationSender implements EmailVerificationSender {
    private final JavaMailSender mailSender;

    @Value("${app.email.from}")
    private String from;

    @Override
    public void send(String email, String firstName, String code) {
        log.info("==========================================================");
        log.info("📧 Sending Email OTP to {}: Code = [{}]", email, code);
        log.info("==========================================================");
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(email);
            message.setSubject("Verify your KisanUnnati Nexus email");
            message.setText("Hello " + (firstName != null ? firstName : "User") + ",\n\nYour verification code is " + code
                    + ". It expires in 10 minutes. If you did not create this account, ignore this message.");
            mailSender.send(message);
            log.info("✅ Verification email successfully delivered to {}", email);
        } catch (Exception e) {
            log.warn("⚠️ SMTP delivery encountered an issue ({}). OTP code [{}] is logged above for development.", e.getMessage(), code);
        }
    }
}
