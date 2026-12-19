package com.ayurcare.config;

import com.ayurcare.entity.User;
import com.ayurcare.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class AdminDataInitializer implements CommandLineRunner {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminDataInitializer(UserRepository users,
                                PasswordEncoder encoder,
                                @Value("${app.admin.email}") String adminEmail,
                                @Value("${app.admin.password}") String adminPassword) {
        this.users = users;
        this.encoder = encoder;
        this.adminEmail = adminEmail.trim().toLowerCase();
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        Optional<User> existing = users.findByEmail(adminEmail);
        if (existing.isEmpty()) {
            User admin = new User(
                    "AyurCare Admin",
                    adminEmail,
                    "0000000000",
                    encoder.encode(adminPassword)
            );
            admin.setRole("ADMIN");
            users.save(admin);
            System.out.println("[ADMIN] Created default admin account: " + adminEmail);
        } else {
            User admin = existing.get();
            if (!"ADMIN".equalsIgnoreCase(admin.getRole())) {
                admin.setRole("ADMIN");
                users.save(admin);
                System.out.println("[ADMIN] Promoted existing account to ADMIN: " + adminEmail);
            }
        }
    }
}