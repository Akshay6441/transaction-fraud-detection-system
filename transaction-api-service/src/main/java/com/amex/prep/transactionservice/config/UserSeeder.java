package com.amex.prep.transactionservice.config;

import com.amex.prep.transactionservice.model.AppUser;
import com.amex.prep.transactionservice.model.Role;
import com.amex.prep.transactionservice.repository.AppUserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * Creates the first "admin" and "analyst" accounts. Afterwards passwords are managed in
 * the app. To recover a lost admin password, set APP_RESET_ADMIN_PASSWORD=true once.
 */
@Component
@Slf4j
public class UserSeeder implements ApplicationRunner {

    private final AppUserRepository repository;
    private final PasswordEncoder encoder;
    private final String adminPassword;
    private final String analystPassword;
    private final boolean resetAdmin;

    public UserSeeder(AppUserRepository repository, PasswordEncoder encoder,
                      @Value("${app.security.admin-password:}") String adminPassword,
                      @Value("${app.security.analyst-password:}") String analystPassword,
                      @Value("${app.security.reset-admin-password:false}") boolean resetAdmin) {
        this.repository = repository;
        this.encoder = encoder;
        this.adminPassword = adminPassword;
        this.analystPassword = analystPassword;
        this.resetAdmin = resetAdmin;
    }

    @Override
    public void run(ApplicationArguments args) {
        seed("admin", adminPassword, Role.ADMIN);
        seed("analyst", analystPassword, Role.ANALYST);
        if (resetAdmin && !adminPassword.isBlank()) {
            repository.findById("admin").ifPresent(admin -> {
                admin.setPasswordHash(encoder.encode(adminPassword));
                admin.setRole(Role.ADMIN);
                admin.setEnabled(true);
                repository.save(admin);
                log.warn("The admin password was reset from configuration. "
                        + "Turn APP_RESET_ADMIN_PASSWORD off again.");
            });
        }
    }

    private void seed(String username, String password, Role role) {
        if (repository.existsById(username)) {
            return;
        }
        String initial = password;
        if (initial.isBlank()) {
            initial = UUID.randomUUID().toString();
            log.warn("No password configured for '{}'. Temporary password: {}", username, initial);
        }
        repository.save(new AppUser(username, encoder.encode(initial), role, true,
                Instant.now(), "system"));
    }
}
