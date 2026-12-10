package com.campusconnect;

import com.campusconnect.model.User;
import com.campusconnect.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;

@SpringBootApplication
public class CampusConnectApplication implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public CampusConnectApplication(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public static void main(String[] args) {
        SpringApplication.run(CampusConnectApplication.class, args);
    }

    @Override
    public void run(String... args) {
        String username = System.getenv("CAMPUSCONNECT_ADMIN_USERNAME");
        String password = System.getenv("CAMPUSCONNECT_ADMIN_PASSWORD");
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            System.out.println("Admin account not seeded. Set CAMPUSCONNECT_ADMIN_USERNAME and CAMPUSCONNECT_ADMIN_PASSWORD.");
            return;
        }
        if (password.length() < 12) {
            throw new IllegalStateException("CAMPUSCONNECT_ADMIN_PASSWORD must contain at least 12 characters.");
        }
        if (!userRepository.existsByUsernameIgnoreCase(username)) {
            userRepository.save(new User(username.trim(), passwordEncoder.encode(password), User.Role.ADMIN));
            System.out.println("Initial administrator account created from environment configuration.");
        }
    }
}
