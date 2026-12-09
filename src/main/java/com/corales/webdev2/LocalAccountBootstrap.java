package com.corales.webdev2;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class LocalAccountBootstrap implements ApplicationRunner {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String readerUsername;
    private final String readerPassword;
    private final String managerUsername;
    private final String managerPassword;

    public LocalAccountBootstrap(
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap.reader.username:}") String readerUsername,
            @Value("${app.bootstrap.reader.password:}") String readerPassword,
            @Value("${app.bootstrap.manager.username:}") String managerUsername,
            @Value("${app.bootstrap.manager.password:}") String managerPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.readerUsername = readerUsername;
        this.readerPassword = readerPassword;
        this.managerUsername = managerUsername;
        this.managerPassword = managerPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        provision(readerUsername, readerPassword, AppRole.READER);
        provision(managerUsername, managerPassword, AppRole.MANAGER);
    }

    private void provision(String configuredUsername, String configuredPassword, AppRole role) {
        String username = configuredUsername == null ? "" : configuredUsername.trim();
        String password = configuredPassword == null ? "" : configuredPassword;
        if (username.isEmpty() && password.isEmpty()) {
            return;
        }
        if (username.isEmpty() || password.isBlank()) {
            throw new IllegalStateException("Both username and password must be configured for " + role);
        }
        if (username.length() > 64 || password.length() < 12) {
            throw new IllegalStateException("Configured local account does not meet the username/password requirements");
        }

        AppUser existing = userRepository.findByUsername(username).orElse(null);
        if (existing != null) {
            if (existing.getRole() != role) {
                throw new IllegalStateException("Configured local account already exists with a different role");
            }
            return;
        }
        userRepository.save(new AppUser(username, passwordEncoder.encode(password), role));
    }
}
