package com.promanage.service.impl;

import com.promanage.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:#{null}}")
    private String fromAddress;

    @Override
    public void sendWelcomeEmail(String email, String fullName, String tenantSlug) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(email);
            message.setSubject("Welcome to " + tenantSlug + " on ProManage");
            message.setText(buildWelcomeText(fullName, tenantSlug));
            if (fromAddress != null && !fromAddress.isBlank()) {
                message.setFrom(fromAddress);
            }
            mailSender.send(message);
            log.info("Welcome email sent to {} for tenant {}", email, tenantSlug);
        } catch (Exception ex) {
            log.error("Failed to send welcome email to {}: {}", email, ex.getMessage(), ex);
            throw new RuntimeException("Email sending failed", ex);
        }
    }

    private String buildWelcomeText(String fullName, String tenantSlug) {
        return "Hello " + fullName + ",\n\n"
            + "Welcome to " + tenantSlug + " on ProManage. We are glad to have you on board.\n\n"
            + "If you need help, reply to this email or contact your tenant admin.\n\n"
            + "Best regards,\n"
            + "The ProManage Team";
    }
}
