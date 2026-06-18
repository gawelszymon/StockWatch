package com.zti.stockwatcher.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

// Mapuje wartości z sekcji "app" w application.yml/env na typowany obiekt Java.
// Dzięki temu zamiast ręcznie czytać env-y, wstrzykujemy AppProperties jako bean.
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String environment,
        String jwtSecretKey,
        Integer accessTokenExpMinutes,
        Integer refreshTokenExpDays,
        String alphaVantageApiKey,
        String corsOrigins,
        Boolean cookieSecure
) {
}
