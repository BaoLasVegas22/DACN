package com.jobconnect.auth.config;

import com.jobconnect.auth.entity.AccountType;
import com.jobconnect.auth.entity.UserAccount;
import com.jobconnect.auth.repository.UserAccountRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminAccountInitializer implements CommandLineRunner {
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthProperties properties;
    private final Clock clock;

    public AdminAccountInitializer(UserAccountRepository users, PasswordEncoder passwordEncoder,
            AuthProperties properties, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        var admin = properties.admin();
        if (!admin.enabled()) return;
        String email = admin.email().trim().toLowerCase(Locale.ROOT);
        var existing = users.findByEmail(email).orElse(null);
        if (existing != null) return;
        var user = new UserAccount(admin.fullName().trim(), email,
                passwordEncoder.encode(admin.password()), AccountType.ADMIN, Instant.now(clock));
        user.activate(Instant.now(clock));
        users.save(user);
    }
}
