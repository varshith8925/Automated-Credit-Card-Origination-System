package com.example.demo.service;

import com.example.demo.dto.*;
import com.example.demo.entity.LoginSession;
import com.example.demo.entity.UserAccount;
import com.example.demo.repository.ApplicationRepository;
import com.example.demo.repository.LoginSessionRepository;
import com.example.demo.repository.UserAccountRepository;
import com.example.demo.repository.VirtualCardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AccountService {

    private static final long SESSION_SECONDS = 60L * 60 * 24 * 14;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserAccountRepository accountRepository;
    private final LoginSessionRepository sessionRepository;
    private final ApplicationRepository applicationRepository;
    private final VirtualCardRepository cardRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public String register(AccountRequest request) {
        String email = normalizeEmail(request.email());
        if (accountRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        UserAccount account = new UserAccount();
        account.setFullName(request.fullName().trim());
        account.setEmail(email);
        account.setPasswordHash(passwordEncoder.encode(request.password()));
        accountRepository.save(account);
        return createSession(account);
    }

    @Transactional
    public String login(LoginRequest request) {
        UserAccount account = accountRepository.findByEmailIgnoreCase(normalizeEmail(request.email()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect."));
        if (!passwordEncoder.matches(request.password(), account.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        }
        return createSession(account);
    }

    @Transactional(readOnly = true)
    public UserAccount requireAccount(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in to continue.");
        }
        return sessionRepository.findByTokenHashAndExpiresAtAfter(hashToken(rawToken), Instant.now())
                .map(LoginSession::getAccount)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Your session has expired. Please log in again."));
    }

    @Transactional
    public void logout(String rawToken) {
        if (rawToken != null && !rawToken.isBlank()) {
            sessionRepository.deleteById(hashToken(rawToken));
        }
    }

    @Transactional(readOnly = true)
    public List<ApplicationHistoryItem> history(UserAccount account) {
        return applicationRepository.findByEmailIgnoreCaseAndCreatedAtGreaterThanEqualOrderByCreatedAtDesc(
                        account.getEmail(), account.getCreatedAt()).stream()
                .map(application -> {
                    var card = cardRepository.findByApplication_Id(application.getId())
                            .map(value -> new CardSummary(value.getId(), value.getCardTier().name(),
                                    value.getCreditLimit(), value.isActive(), value.getExpiryDate()))
                            .orElse(null);
                    return new ApplicationHistoryItem(application.getId(), application.getStatus().name(),
                            application.getCreatedAt(), application.getRejectionReason(), card);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<CardDetails> cardDetails(UserAccount account) {
        return cardRepository.findFirstByApplication_EmailIgnoreCaseAndApplication_CreatedAtGreaterThanEqualOrderByApplication_CreatedAtAsc(
                        account.getEmail(), account.getCreatedAt())
                .map(card -> new CardDetails(card.getApplication().getApplicantName(), card.getCardNumber(),
                        card.getExpiryDate(), card.getCardTier().name(), card.getCvv(),
                        card.getCreditLimit(), card.isActive()));
    }

    @Transactional
    public MessageResponse changeCardPin(UserAccount account, ChangeCardPinRequest request) {
        var card = cardRepository.findFirstByApplication_EmailIgnoreCaseAndApplication_CreatedAtGreaterThanEqualOrderByApplication_CreatedAtAsc(
                        account.getEmail(), account.getCreatedAt())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "You do not have a card to update."));
        if (!card.isActive() || card.getPinHash() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Activate your card before changing its PIN.");
        }
        if (!passwordEncoder.matches(request.currentPin(), card.getPinHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current card PIN is incorrect.");
        }
        card.setPinHash(passwordEncoder.encode(request.newPin()));
        cardRepository.save(card);
        return new MessageResponse("Card PIN updated successfully.");
    }

    @Transactional
    public AccountProfile updateProfile(UserAccount account, ProfileUpdateRequest request) {
        account.setFullName(request.fullName().trim());
        if (request.newPassword() != null && !request.newPassword().isBlank()) {
            if (request.currentPassword() == null
                    || !passwordEncoder.matches(request.currentPassword(), account.getPasswordHash())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter your current password to set a new password.");
            }
            account.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        }
        UserAccount saved = accountRepository.save(account);
        return new AccountProfile(saved.getFullName(), saved.getEmail());
    }

    public AccountProfile profile(UserAccount account) {
        return new AccountProfile(account.getFullName(), account.getEmail());
    }

    public long sessionSeconds() {
        return SESSION_SECONDS;
    }

    private String createSession(UserAccount account) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        LoginSession session = new LoginSession();
        session.setTokenHash(hashToken(rawToken));
        session.setAccount(account);
        session.setExpiresAt(Instant.now().plusSeconds(SESSION_SECONDS));
        sessionRepository.save(session);
        return rawToken;
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }
}
