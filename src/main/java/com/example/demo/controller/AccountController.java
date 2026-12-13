package com.example.demo.controller;

import com.example.demo.dto.*;
import com.example.demo.entity.UserAccount;
import com.example.demo.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/account")
@RequiredArgsConstructor
public class AccountController {

    private static final String COOKIE_NAME = "cardline_session";

    private final AccountService accountService;

    @Value("${app.auth.cookie-secure:false}")
    private boolean secureCookie;

    @PostMapping("/register")
    public ResponseEntity<AccountProfile> register(@Valid @RequestBody AccountRequest request) {
        String token = accountService.register(request);
        UserAccount account = accountService.requireAccount(token);
        return ResponseEntity.status(201).header(HttpHeaders.SET_COOKIE, sessionCookie(token).toString())
                .body(accountService.profile(account));
    }

    @PostMapping("/login")
    public ResponseEntity<AccountProfile> login(@Valid @RequestBody LoginRequest request) {
        String token = accountService.login(request);
        UserAccount account = accountService.requireAccount(token);
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, sessionCookie(token).toString())
                .body(accountService.profile(account));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = COOKIE_NAME, required = false) String token) {
        accountService.logout(token);
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, expiredCookie().toString()).build();
    }

    @GetMapping("/profile")
    public AccountProfile profile(@CookieValue(name = COOKIE_NAME, required = false) String token) {
        return accountService.profile(accountService.requireAccount(token));
    }

    @PutMapping("/profile")
    public AccountProfile updateProfile(@CookieValue(name = COOKIE_NAME, required = false) String token,
                                        @Valid @RequestBody ProfileUpdateRequest request) {
        return accountService.updateProfile(accountService.requireAccount(token), request);
    }

    @GetMapping("/applications")
    public List<ApplicationHistoryItem> applications(
            @CookieValue(name = COOKIE_NAME, required = false) String token) {
        return accountService.history(accountService.requireAccount(token));
    }

    @GetMapping("/card")
    public ResponseEntity<CardDetails> card(
            @CookieValue(name = COOKIE_NAME, required = false) String token) {
        return accountService.cardDetails(accountService.requireAccount(token))
                .map(details -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(details))
                .orElseGet(() -> ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build());
    }

    @PutMapping("/card/pin")
    public MessageResponse changeCardPin(@CookieValue(name = COOKIE_NAME, required = false) String token,
                                         @Valid @RequestBody ChangeCardPinRequest request) {
        return accountService.changeCardPin(accountService.requireAccount(token), request);
    }

    private ResponseCookie sessionCookie(String token) {
        return ResponseCookie.from(COOKIE_NAME, token).httpOnly(true).secure(secureCookie)
                .sameSite("Strict").path("/").maxAge(accountService.sessionSeconds()).build();
    }

    private ResponseCookie expiredCookie() {
        return ResponseCookie.from(COOKIE_NAME, "").httpOnly(true).secure(secureCookie)
                .sameSite("Strict").path("/").maxAge(0).build();
    }
}
