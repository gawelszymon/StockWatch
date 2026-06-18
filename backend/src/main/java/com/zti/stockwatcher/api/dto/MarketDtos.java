package com.zti.stockwatcher.api.dto;

import java.time.OffsetDateTime;
import java.util.List;

public class MarketDtos {
    // Wynik wyszukiwarki spółek (symbol + nazwa).
    public record CompanySearchResult(String symbol, String name) {
    }

    // Aktualna wycena instrumentu.
    public record QuoteResponse(
            String symbol,
            Double price,
            String currency,
            OffsetDateTime updatedAt
    ) {
    }

    // Punkt na wykresie cenowym.
    public record ChartPoint(
            OffsetDateTime timestamp,
            Double price
    ) {
    }

    // Odpowiedź dla wykresu: parametry + lista punktów.
    public record ChartResponse(
            String symbol,
            String range,
            String interval,
            List<ChartPoint> points
    ) {
    }

    // Zdarzenie wysyłane w strumieniu SSE.
    public record PriceEvent(
            String symbol,
            Double price,
            OffsetDateTime ts
    ) {
    }
}
