package com.zti.stockwatcher.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

// DTO (Data Transfer Object) to obiekt służący wyłącznie do przenoszenia danych
// między warstwami aplikacji (tu: API <-> frontend), bez logiki biznesowej.
// Dzięki DTO oddzielamy format wejścia/wyjścia HTTP od encji bazodanowych.
public class AuthDtos {
    // Payload wejściowy rejestracji; adnotacje walidują dane zanim trafią do serwisu.
    public record RegisterRequest(
            @Email @NotBlank String email,
            @NotBlank @Size(min = 8, max = 128) String password
    ) {
    }

    // Payload wejściowy logowania.
    public record LoginRequest(
            @Email @NotBlank String email,
            @NotBlank String password
    ) {
    }

    // Dane użytkownika zwracane do frontendu.
    public record UserResponse(
            Long id,
            String email,
            OffsetDateTime createdAt
    ) {
    }

    // Główna odpowiedź endpointów auth - opakowuje obiekt user.
    public record AuthResponse(UserResponse user) {
    }
}
