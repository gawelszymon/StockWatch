package com.zti.stockwatcher.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;

@Configuration
// Rejestruje AppProperties jako "bean konfiguracyjny", żeby można go było wstrzykiwać do klas.
@EnableConfigurationProperties(AppProperties.class)
public class AppConfig {

    // @Bean = obiekt zarządzany przez Spring (tworzony raz i wstrzykiwany tam, gdzie potrzebny).
    // Ten bean odpowiada za bezpieczne haszowanie i weryfikację haseł użytkowników.
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Wspólny klient HTTP używany do wywołań zewnętrznych API (np. Alpha Vantage).
    @Bean
    public RestClient restClient() {
        return RestClient.create();
    }

    // Konfiguracja CORS dla całej aplikacji.
    // Pozwala frontendowi z dozwolonych originów wykonywać zapytania z ciasteczkami auth.
    @Bean
    public WebMvcConfigurer corsConfigurer(AppProperties appProperties) {
        String[] allowedOrigins = Arrays.stream(appProperties.corsOrigins().split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .toArray(String[]::new);
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/**")
                        .allowedOrigins(allowedOrigins)
                        .allowedMethods("GET", "POST", "DELETE", "OPTIONS")
                        .allowedHeaders("*")
                        .allowCredentials(true);
            }
        };
    }
}
