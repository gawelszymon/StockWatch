package com.zti.stockwatcher.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zti.stockwatcher.api.dto.MarketDtos;
import com.zti.stockwatcher.config.AppProperties;
import com.zti.stockwatcher.events.TrackEvent;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Serwis danych rynkowych:
// - wyszukiwanie spółek: realne zapytanie do Alpha Vantage (SYMBOL_SEARCH),
// - quote/chart/stream.
@Service
public class MarketService {
    private static final List<MarketDtos.CompanySearchResult> MOCK_COMPANIES = List.of(
            new MarketDtos.CompanySearchResult("AAPL", "Apple Inc."),
            new MarketDtos.CompanySearchResult("MSFT", "Microsoft Corporation"),
            new MarketDtos.CompanySearchResult("GOOGL", "Alphabet Inc."),
            new MarketDtos.CompanySearchResult("AMZN", "Amazon.com, Inc."),
            new MarketDtos.CompanySearchResult("TSLA", "Tesla, Inc."),
            new MarketDtos.CompanySearchResult("NVDA", "NVIDIA Corporation")
    );

    private final AppProperties appProperties;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public MarketService(AppProperties appProperties, RestClient restClient, ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.restClient = restClient;
        this.objectMapper = objectMapper;
    }

    @TrackEvent("market.search")
    public List<MarketDtos.CompanySearchResult> searchCompanies(String query) {
        String lowered = query.toLowerCase();
        // Brak klucza API => tryb lokalny/offline.
        // Zwracamy wynik filtrowany z listy testowej, żeby UI działał bez zewnętrznego API.
        if (appProperties.alphaVantageApiKey() == null || appProperties.alphaVantageApiKey().isBlank()) {
            return MOCK_COMPANIES.stream()
                    .filter(company -> company.symbol().toLowerCase().contains(lowered)
                            || company.name().toLowerCase().contains(lowered))
                    .toList();
        }
        try {
            // Komunikacja z Alpha Vantage:
            // GET https://www.alphavantage.co/query?function=SYMBOL_SEARCH&keywords={query}&apikey={key}
            // `keywords` to fraza wpisana przez użytkownika (symbol lub nazwa spółki).
            String body = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .scheme("https")
                            .host("www.alphavantage.co")
                            .path("/query")
                            .queryParam("function", "SYMBOL_SEARCH")
                            .queryParam("keywords", query)
                            .queryParam("apikey", appProperties.alphaVantageApiKey())
                            .build())
                    .retrieve()
                    .body(String.class);
            JsonNode root = objectMapper.readTree(body);
            // Alpha zwraca listę kandydatów w polu `bestMatches`.
            JsonNode matches = root.path("bestMatches");
            List<MarketDtos.CompanySearchResult> results = new ArrayList<>();
            for (JsonNode item : matches) {
                // Nazwy pól są zgodne 1:1 z payloadem Alpha Vantage:
                // `1. symbol`, `2. name`, dlatego mapujemy je ręcznie.
                String symbol = item.path("1. symbol").asText();
                String name = item.path("2. name").asText();
                if (!symbol.isBlank() && !name.isBlank()) {
                    results.add(new MarketDtos.CompanySearchResult(symbol, name));
                }
            }
            return results;
        } catch (Exception ex) {
            // Fallback bezpieczeństwa:
            // przy błędzie sieci/parsowania/rate limitu Alpha zwracamy dane lokalne,
            // żeby endpoint nie był twardo niedostępny dla frontendu.
            return MOCK_COMPANIES.stream()
                    .filter(company -> company.symbol().toLowerCase().contains(lowered)
                            || company.name().toLowerCase().contains(lowered))
                    .toList();
        }
    }

    public List<MarketDtos.QuoteResponse> getQuotes(List<String> symbols) {
        // Mock cen (deterministyczny per symbol + czas), brak wywołania Alpha Vantage.
        OffsetDateTime now = OffsetDateTime.now();
        List<MarketDtos.QuoteResponse> quotes = new ArrayList<>();
        for (String symbol : symbols) {
            Random random = new Random((symbol + now.getHour() + now.getMinute()).hashCode());
            quotes.add(new MarketDtos.QuoteResponse(
                    symbol,
                    round(50 + random.nextDouble() * 200),
                    "USD",
                    now
            ));
        }
        return quotes;
    }

    public MarketDtos.ChartResponse getChart(String symbol, String range, String interval) {
        // Mock punktów wykresu, brak wywołania Alpha Vantage.
        int pointsCount = 120;
        int stepMinutes = "1m".equals(interval) ? 1 : 5;
        OffsetDateTime start = OffsetDateTime.now().minusMinutes((long) pointsCount * stepMinutes);
        Random random = new Random((symbol + range + interval).hashCode());
        double price = 100 + random.nextDouble() * 50;
        List<MarketDtos.ChartPoint> points = new ArrayList<>();

        for (int i = 0; i < pointsCount; i++) {
            price += random.nextDouble() * 3 - 1.5;
            points.add(new MarketDtos.ChartPoint(
                    start.plusMinutes((long) i * stepMinutes),
                    round(Math.max(price, 1))
            ));
        }
        return new MarketDtos.ChartResponse(symbol, range, interval, points);
    }

    public List<MarketDtos.PriceEvent> streamPrices(List<String> symbols) {
        OffsetDateTime now = OffsetDateTime.now();
        List<MarketDtos.PriceEvent> prices = new ArrayList<>();
        for (String symbol : symbols) {
            Random random = new Random((symbol + now.getSecond()).hashCode());
            prices.add(new MarketDtos.PriceEvent(symbol, round(50 + random.nextDouble() * 200), now));
        }
        return prices;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
