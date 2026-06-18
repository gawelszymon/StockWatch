package com.zti.stockwatcher.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.List;

public class WatchlistDtos {
    // Request dodawania pozycji do watchlisty (symbol + nazwa spółki).
    public record AddWatchlistItemRequest(
            @NotBlank @Size(min = 1, max = 16) String symbol,
            @NotBlank @Size(min = 1, max = 255) String companyName
    ) {
    }

    // Pojedynczy element watchlisty zwracany w odpowiedziach API.
    public record WatchlistItemResponse(
            String symbol,
            String companyName,
            OffsetDateTime addedAt
    ) {
    }

    // Lista elementów watchlisty aktualnie zalogowanego użytkownika.
    public record WatchlistResponse(List<WatchlistItemResponse> items) {
    }
}
