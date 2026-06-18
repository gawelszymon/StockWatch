package com.zti.stockwatcher.security;

import com.zti.stockwatcher.config.AppProperties;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

// Komponent do centralnego ustawiania i czyszczenia ciasteczek auth
// (access_token / refresh_token) z właściwymi flagami bezpieczeństwa.
@Component
public class CookieFactory {
    private final AppProperties appProperties;

    public CookieFactory(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public void setAuthCookies(HttpServletResponse response, String accessToken, String refreshToken) {
        addCookie(response, "access_token", accessToken, appProperties.accessTokenExpMinutes() * 60);
        addCookie(response, "refresh_token", refreshToken, appProperties.refreshTokenExpDays() * 24 * 60 * 60);
    }

    public void clearAuthCookies(HttpServletResponse response) {
        addCookie(response, "access_token", "", 0);
        addCookie(response, "refresh_token", "", 0);
    }

    private void addCookie(HttpServletResponse response, String name, String value, int maxAge) {
        ResponseCookie cookie = ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(Boolean.TRUE.equals(appProperties.cookieSecure()))
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build();
        response.addHeader("Set-Cookie", cookie.toString());
    }
}
