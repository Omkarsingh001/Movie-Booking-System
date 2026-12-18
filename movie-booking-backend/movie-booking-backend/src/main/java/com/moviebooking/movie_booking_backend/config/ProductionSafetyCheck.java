package com.moviebooking.movie_booking_backend.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;

@Component
@Profile("prod")
@Slf4j
public class ProductionSafetyCheck {

    public ProductionSafetyCheck(@Value("${app.jwt.secret}") String jwtSecret,
                                 @Value("${app.admin.password}") String adminPassword,
                                 @Value("${razorpay.key-id}") String razorpayKeyId,
                                 @Value("${app.cors.allowed-origins}") String corsOrigins) {

        if (jwtSecret.length() < 32 || jwtSecret.startsWith("dev-only")) {
            throw new IllegalStateException("JWT_SECRET must be a long random value in production");
        }
        if ("Admin@12345".equals(adminPassword)) {
            throw new IllegalStateException("ADMIN_PASSWORD must be changed in production");
        }

        if (razorpayKeyId.isBlank()) {
            log.warn("Razorpay keys are not configured: payments will fail");
        } else if (!razorpayKeyId.startsWith("rzp_test_")) {
            log.warn("The Razorpay key is NOT a test key: real money would be charged");
        }
        if (corsOrigins.contains("localhost")) {
            log.warn("CORS still allows localhost origins");
        }
    }
}
