package com.stride.fitness.security;

import com.stride.fitness.persistence.FitnessAccountEntity;
import com.stride.fitness.persistence.FitnessAccountRepository;
import com.stride.fitness.persistence.AccountRole;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {
    private final FitnessAccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(FitnessAccountRepository accountRepository, PasswordEncoder passwordEncoder) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public FitnessAccountEntity register(String email, String password) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (accountRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new AccountConflictException("An account with this email already exists.");
        }
        int passwordBytes = password.getBytes(StandardCharsets.UTF_8).length;
        if (password.length() < 12 || passwordBytes > 72) {
            throw new IllegalArgumentException("Use a password of at least 12 characters and no more than 72 UTF-8 bytes.");
        }
        try {
            return accountRepository.saveAndFlush(
                new FitnessAccountEntity(normalizedEmail, passwordEncoder.encode(password), AccountRole.USER));
        } catch (DataIntegrityViolationException exception) {
            throw new AccountConflictException("An account with this email already exists.");
        }
    }
}
