package com.zti.stockwatcher.api;

import com.zti.stockwatcher.api.dto.WatchlistDtos;
import com.zti.stockwatcher.model.User;
import com.zti.stockwatcher.security.AuthContextService;
import com.zti.stockwatcher.service.WatchlistService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/watchlists")
public class WatchlistController {
    private final WatchlistService watchlistService;
    private final AuthContextService authContextService;

    public WatchlistController(WatchlistService watchlistService, AuthContextService authContextService) {
        this.watchlistService = watchlistService;
        this.authContextService = authContextService;
    }

    @GetMapping("/me")
    public WatchlistDtos.WatchlistResponse getWatchlist(
            @CookieValue(value = "access_token", required = false) String accessToken
    ) {
        User user = authContextService.requireAccessUser(accessToken);
        return watchlistService.getWatchlist(user);
    }

    @PostMapping("/me/items")
    // Przebieg: walidacja requestu -> autoryzacja z cookie -> zapis w serwisie -> HTTP 201.
    public ResponseEntity<WatchlistDtos.WatchlistItemResponse> addItem(
            @CookieValue(value = "access_token", required = false) String accessToken,
            @Valid @RequestBody WatchlistDtos.AddWatchlistItemRequest request
    ) {
        User user = authContextService.requireAccessUser(accessToken);
        return ResponseEntity.status(201).body(watchlistService.add(user, request));
    }

    @DeleteMapping("/me/items/{symbol}")
    public ResponseEntity<Void> removeItem(
            @CookieValue(value = "access_token", required = false) String accessToken,
            @PathVariable String symbol
    ) {
        User user = authContextService.requireAccessUser(accessToken);
        watchlistService.remove(user, symbol);
        return ResponseEntity.noContent().build();
    }
}
