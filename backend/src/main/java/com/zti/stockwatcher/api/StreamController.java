package com.zti.stockwatcher.api;

import com.zti.stockwatcher.api.dto.MarketDtos;
import com.zti.stockwatcher.security.AuthContextService;
import com.zti.stockwatcher.service.MarketService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/v1/stream")
public class StreamController {
    private final AuthContextService authContextService;
    private final MarketService marketService;
    private final ObjectMapper objectMapper;

    public StreamController(AuthContextService authContextService, MarketService marketService, ObjectMapper objectMapper) {
        this.authContextService = authContextService;
        this.marketService = marketService;
        this.objectMapper = objectMapper;
    }

    @GetMapping(value = "/prices", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    // Endpoint SSE: po autoryzacji utrzymuje otwarte połączenie i cyklicznie wysyła eventy "prices".
    public SseEmitter streamPrices(
            @CookieValue(value = "access_token", required = false) String accessToken,
            @RequestParam("symbols") String symbols
    ) {
        authContextService.requireAccessUser(accessToken);
        List<String> parsedSymbols = List.of(symbols.split(",")).stream()
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .map(String::toUpperCase)
                .toList();

        // 0L = brak limitu czasu po stronie emitera (połączenie zamykamy ręcznie przy timeout/error/completion).
        SseEmitter emitter = new SseEmitter(0L);
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

        // Co 2 sekundy pobieramy dane i pushujemy je do klienta przez SSE.
        scheduler.scheduleAtFixedRate(() -> {
            try {
                List<MarketDtos.PriceEvent> payload = marketService.streamPrices(parsedSymbols);
                emitter.send(SseEmitter.event()
                        .name("prices")
                        .data(objectMapper.writeValueAsString(payload)));
            } catch (Exception ex) {
                emitter.completeWithError(ex);
                scheduler.shutdown();
            }
        }, 0, 2, TimeUnit.SECONDS);

        emitter.onCompletion(scheduler::shutdown);
        emitter.onTimeout(() -> {
            emitter.complete();
            scheduler.shutdown();
        });

        return emitter;
    }
}
