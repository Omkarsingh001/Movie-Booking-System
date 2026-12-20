
package com.moviebooking.movie_booking_backend.config;

import com.moviebooking.movie_booking_backend.entity.Role;
import com.moviebooking.movie_booking_backend.entity.User;
import com.moviebooking.movie_booking_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Override
    public void run(String... args) {

        String email = adminEmail.trim().toLowerCase();

        if (adminPassword == null || adminPassword.isBlank()) {
            throw new IllegalStateException(
                    "ADMIN_PASSWORD is not configured"
            );
        }

        User admin = userRepository.findByEmail(email)
                .orElseGet(() -> {
                    User newAdmin = new User();
                    newAdmin.setFullName("Administrator");
                    newAdmin.setEmail(email);
                    return newAdmin;
                });

        // Synchronize the password with the Render environment variable
        if (admin.getPasswordHash() == null ||
                !passwordEncoder.matches(
                        adminPassword,
                        admin.getPasswordHash()
                )) {

            admin.setPasswordHash(
                    passwordEncoder.encode(adminPassword)
            );
        }

        admin.setRole(Role.ADMIN);

        userRepository.save(admin);
    }
}
