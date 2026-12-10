package com.campusconnect;

import com.campusconnect.model.User;
import com.campusconnect.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.StringUtils;

@SpringBootApplication
public class CampusConnectApplication implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;
    private final JdbcTemplate jdbcTemplate;

    public CampusConnectApplication(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            Environment environment,
            JdbcTemplate jdbcTemplate) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
        this.jdbcTemplate = jdbcTemplate;
    }

    public static void main(String[] args) {
        SpringApplication.run(CampusConnectApplication.class, args);
    }

    private void migrateDemoStatusConstraints() {
        try {
            migrateStatusColumn("complaints");
            migrateStatusColumn("complaint_status_history");
        } catch (Exception exception) {
            System.out.println("Demo status constraint migration could not complete: " + exception.getMessage());
        }
    }

    private void migrateStatusColumn(String tableName) {
        try {
            jdbcTemplate.execute("alter table " + tableName + " alter column status rename to status_old");
            jdbcTemplate.execute("alter table " + tableName +
                    " add column status varchar(16) default 'PENDING' not null");
            jdbcTemplate.execute("update " + tableName + " set status = status_old");
            jdbcTemplate.execute("alter table " + tableName + " drop column status_old");
        } catch (Exception exception) {
            System.out.println("Could not migrate " + tableName + " status column: " + exception.getMessage());
        }
    }

    @Override
    public void run(String... args) {
        if (environment.acceptsProfiles(Profiles.of("demo"))) {
            migrateDemoStatusConstraints();
        }
        String username = System.getenv("CAMPUSCONNECT_ADMIN_USERNAME");
        String password = System.getenv("CAMPUSCONNECT_ADMIN_PASSWORD");
        boolean demoSeed = false;
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            if (environment.acceptsProfiles(Profiles.of("demo"))) {
                username = "campus-admin";
                password = "CampusAdmin123!";
                demoSeed = true;
            } else {
                System.out.println("Admin account not seeded. Set CAMPUSCONNECT_ADMIN_USERNAME and CAMPUSCONNECT_ADMIN_PASSWORD.");
                return;
            }
        }
        if (password.length() < 12) {
            throw new IllegalStateException("CAMPUSCONNECT_ADMIN_PASSWORD must contain at least 12 characters.");
        }
        if (!userRepository.existsByUsernameIgnoreCase(username)) {
            userRepository.save(new User(username.trim(), passwordEncoder.encode(password), User.Role.ADMIN));
            System.out.println(demoSeed
                    ? "Demo administrator account created: campus-admin"
                    : "Initial administrator account created from environment configuration.");
        }
    }
}
