package com.promanage.service;

public interface EmailService {
    void sendWelcomeEmail(String email, String fullName, String tenantSlug);
}
