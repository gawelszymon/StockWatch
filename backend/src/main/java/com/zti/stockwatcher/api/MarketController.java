package com.zti.stockwatcher.api;

import com.zti.stockwatcher.api.dto.MarketDtos;
import com.zti.stockwatcher.security.AuthContextService;
import com.zti.stockwatcher.service.MarketService;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class MarketController {
    private final MarketService marketService;
    private final AuthContextService authContextService;

    public MarketController(MarketService marketService, AuthContextService authContextService) {
        this.marketService = marketService;
        this.authContextService = authContextService;
    }

    @GetMapping("/companies/search")
    public List<MarketDtos.CompanySearchResult> searchCompanies(
            @CookieValue(value = "access_token", required = false) String accessToken,
            @RequestParam("q") String query
    ) {
        authContextService.requireAccessUser(accessToken);
        return marketService.searchCompanies(query);
    }

    @GetMapping("/markets/quotes")
    public List<MarketDtos.QuoteResponse> getQuotes(
            @CookieValue(value = "access_token", required = false) String accessToken,
            @RequestParam("symbols") String symbols
    ) {
        authContextService.requireAccessUser(accessToken);
        List<String> parsed = List.of(symbols.split(",")).stream()
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .map(String::toUpperCase)
                .toList();
        return marketService.getQuotes(parsed);
    }

    @GetMapping("/markets/charts/{symbol}")
    public MarketDtos.ChartResponse getChart(
            @CookieValue(value = "access_token", required = false) String accessToken,
            @PathVariable String symbol,
            @RequestParam(defaultValue = "1D") String range,
            @RequestParam(defaultValue = "1m") String interval
    ) {
        authContextService.requireAccessUser(accessToken);
        return marketService.getChart(symbol.toUpperCase(), range, interval);
    }
}
