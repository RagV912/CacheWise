package com.cachewise.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.cachewise.entity.UserAccount;
import com.cachewise.repository.UserAccountRepository;
import com.cachewise.repository.QueryLogRepository;

@Component
public class DemoAccountBootstrap implements ApplicationRunner {

    private final UserAccountRepository repository;
    private final QueryLogRepository queryLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String email;
    private final String password;

    public DemoAccountBootstrap(
            UserAccountRepository repository,
            QueryLogRepository queryLogRepository,
            PasswordEncoder passwordEncoder,
            @Value("${cachewise.auth.username}") String username,
            @Value("${cachewise.auth.email:demo@cachewise.local}") String email,
            @Value("${cachewise.auth.password}") String password) {

        this.repository = repository;
        this.queryLogRepository = queryLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.username = username.trim();
        this.email = email.trim().toLowerCase();
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (repository.findByUsernameIgnoreCase(username).isEmpty()) {

        if (repository.findByEmailIgnoreCase(email).isPresent()) {
            throw new IllegalStateException(
                    "Demo account email already belongs to another account. "
                    + "Set CACHEWISE_AUTH_EMAIL to a different address.");
        }

        UserAccount account = new UserAccount();
        account.setFullName("CacheWise Demo");
        account.setUsername(username);
        account.setEmail(email);
        account.setPasswordHash(passwordEncoder.encode(password));
        account.setRole("USER");
        account.setEnabled(true);

        repository.save(account);
        }

        // Attribute historical rows to the original demo account without deleting data.
        // New records always receive their authenticated owner in CacheEngineService.
        queryLogRepository.attributeLegacyRowsTo(username);
    }
}
