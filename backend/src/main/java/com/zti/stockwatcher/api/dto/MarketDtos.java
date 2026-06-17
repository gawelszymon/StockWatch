package com.zti.stockwatcher.api.dto;

import java.time.OffsetDateTime;
import java.util.List;

public class MarketDtos {
    public record CompanySearchResult(String symbol, String name) {
    }

    public record QuoteResponse(
            String symbol,
            Double price,
            String currency,
            OffsetDateTime updatedAt
    ) {
    }

    public record ChartPoint(
            OffsetDateTime timestamp,
            Double price
    ) {
    }

    public record ChartResponse(
            String symbol,
            String range,
            String interval,
            List<ChartPoint> points
    ) {
    }

    public record PriceEvent(
            String symbol,
            Double price,
            OffsetDateTime ts
    ) {
    }
}
