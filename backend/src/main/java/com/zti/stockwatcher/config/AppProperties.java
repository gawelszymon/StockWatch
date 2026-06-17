package com.zti.stockwatcher.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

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
