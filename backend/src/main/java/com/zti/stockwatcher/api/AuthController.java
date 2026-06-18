package com.zti.stockwatcher.api;

import com.zti.stockwatcher.api.dto.AuthDtos;
import com.zti.stockwatcher.model.User;
import com.zti.stockwatcher.security.AuthContextService;
import com.zti.stockwatcher.security.CookieFactory;
import com.zti.stockwatcher.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;
    private final CookieFactory cookieFactory;
    private final AuthContextService authContextService;

    public AuthController(AuthService authService, CookieFactory cookieFactory, AuthContextService authContextService) {
        this.authService = authService;
        this.cookieFactory = cookieFactory;
        this.authContextService = authContextService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthDtos.AuthResponse> register(
            @Valid @RequestBody AuthDtos.RegisterRequest request,
            HttpServletResponse response
    ) {
        AuthService.AuthResult result = authService.register(request);
        cookieFactory.setAuthCookies(response, result.accessToken(), result.refreshToken());
        return ResponseEntity.status(201).body(new AuthDtos.AuthResponse(result.user()));
    }

    @PostMapping("/login")
    // DTO usage:
    // - wejście: AuthDtos.LoginRequest (payload z frontendu, walidowany przez @Valid)
    // - wyjście: AuthDtos.AuthResponse (ustrukturyzowana odpowiedź API)
    public AuthDtos.AuthResponse login(
            @Valid @RequestBody AuthDtos.LoginRequest request,
            HttpServletResponse response
    ) {
        AuthService.AuthResult result = authService.login(request);
        cookieFactory.setAuthCookies(response, result.accessToken(), result.refreshToken());
        return new AuthDtos.AuthResponse(result.user());
    }

    @PostMapping("/refresh")
    public AuthDtos.AuthResponse refresh(
            @CookieValue(value = "refresh_token", required = false) String refreshToken,
            HttpServletResponse response
    ) {
        User user = authContextService.requireRefreshUser(refreshToken);
        AuthService.AuthResult result = authService.refresh(user);
        cookieFactory.setAuthCookies(response, result.accessToken(), result.refreshToken());
        return new AuthDtos.AuthResponse(result.user());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletResponse response) {
        cookieFactory.clearAuthCookies(response);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public AuthDtos.UserResponse me(
            @CookieValue(value = "access_token", required = false) String accessToken
    ) {
        User user = authContextService.requireAccessUser(accessToken);
        return new AuthDtos.UserResponse(user.getId(), user.getEmail(), user.getCreatedAt());
    }
}
