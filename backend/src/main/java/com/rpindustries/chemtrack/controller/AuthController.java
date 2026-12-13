package com.rpindustries.chemtrack.controller;

import com.rpindustries.chemtrack.dto.*;
import com.rpindustries.chemtrack.entity.UserAccount;
import com.rpindustries.chemtrack.service.AuthAndUserService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String REFRESH_COOKIE_NAME = "chemtrack_refresh";

    private final AuthAndUserService authService;

    @Value("${chemtrack.cookie.secure:false}")
    private boolean secureCookie;

    @Value("${chemtrack.jwt.refresh-expiration-ms:604800000}")
    private long refreshExpirationMs;

    public AuthController(AuthAndUserService authService) {
        this.authService = authService;
    }

    @PostMapping("/signup")
    public ResponseEntity<AuthResponse> signup(@Valid @RequestBody SignupRequest request,
                                               HttpServletResponse response) {
        AuthAndUserService.AuthBundle bundle = authService.signup(request);
        attachRefreshCookie(response, bundle.getRawRefreshToken(), refreshExpirationMs);
        return ResponseEntity.status(HttpStatus.CREATED).body(bundle.getResponse());
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request,
                                              HttpServletResponse response) {
        AuthAndUserService.AuthBundle bundle = authService.login(request);
        attachRefreshCookie(response, bundle.getRawRefreshToken(), refreshExpirationMs);
        return ResponseEntity.ok(bundle.getResponse());
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(HttpServletRequest request, HttpServletResponse response) {
        String rawRefresh = extractRefreshCookie(request);
        AuthAndUserService.AuthBundle bundle = authService.refreshAccessToken(rawRefresh);
        attachRefreshCookie(response, bundle.getRawRefreshToken(), refreshExpirationMs);
        return ResponseEntity.ok(bundle.getResponse());
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(HttpServletRequest request,
                                                      HttpServletResponse response,
                                                      Authentication auth) {
        String rawRefresh = extractRefreshCookie(request);
        authService.logout(rawRefresh, auth != null ? auth.getName() : null);
        attachRefreshCookie(response, "", 0);
        return ResponseEntity.ok(Map.of("message", "Signed out cleanly."));
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, String>> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                                              Authentication auth) {
        authService.changePassword(auth.getName(), request);
        return ResponseEntity.ok(Map.of("message", "Password updated successfully."));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, String>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPasswordReset(request);
        return ResponseEntity.ok(Map.of("message", "Password reset successfully. You may now sign in."));
    }

    @GetMapping("/me")
    public ResponseEntity<UserSummaryDto> me(Authentication auth) {
        UserAccount u = authService.getByUsername(auth.getName());
        return ResponseEntity.ok(UserSummaryDto.from(u));
    }

    private void attachRefreshCookie(HttpServletResponse response, String tokenValue, long maxAgeMs) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE_NAME, tokenValue)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Lax")
                .path("/api/v1/auth")
                .maxAge(maxAgeMs <= 0 ? Duration.ZERO : Duration.ofMillis(maxAgeMs))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String extractRefreshCookie(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        for (Cookie c : request.getCookies()) {
            if (REFRESH_COOKIE_NAME.equals(c.getName())) {
                return c.getValue();
            }
        }
        return null;
    }
}
