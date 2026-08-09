package com.itinerarybuilder.auth;

import com.itinerarybuilder.common.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final LoginRateLimiter loginRateLimiter;

    public AuthController(AuthService authService, LoginRateLimiter loginRateLimiter) {
        this.authService = authService;
        this.loginRateLimiter = loginRateLimiter;
    }

    @PostMapping("/login")
    public AuthDtos.AuthResponse login(@Valid @RequestBody AuthDtos.LoginRequest request, HttpServletRequest httpRequest) {
        String key = clientKey(httpRequest, request.email());
        if (loginRateLimiter.isBlocked(key)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many login attempts. Try again in a few minutes.");
        }
        try {
            AuthDtos.AuthResponse response = authService.login(request);
            loginRateLimiter.recordSuccess(key);
            return response;
        } catch (ApiException ex) {
            loginRateLimiter.recordFailure(key);
            throw ex;
        }
    }

    private String clientKey(HttpServletRequest request, String email) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        String ip = (forwardedFor == null || forwardedFor.isBlank())
                ? request.getRemoteAddr()
                : forwardedFor.split(",")[0].trim();
        return ip + ":" + (email == null ? "" : email.trim().toLowerCase());
    }

    @PostMapping("/refresh")
    public AuthDtos.AuthResponse refresh(@Valid @RequestBody AuthDtos.RefreshRequest request) {
        return authService.refresh(request);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody AuthDtos.RefreshRequest request) {
        authService.logout(request);
    }
}
