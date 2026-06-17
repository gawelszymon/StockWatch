package com.zti.stockwatcher.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.List;

public class WatchlistDtos {
    public record AddWatchlistItemRequest(
            @NotBlank @Size(min = 1, max = 16) String symbol,
            @NotBlank @Size(min = 1, max = 255) String companyName
    ) {
    }

    public record WatchlistItemResponse(
            String symbol,
            String companyName,
            OffsetDateTime addedAt
    ) {
    }

    public record WatchlistResponse(List<WatchlistItemResponse> items) {
    }
}
