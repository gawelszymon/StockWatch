package com.zti.stockwatcher.service;

import com.zti.stockwatcher.api.dto.WatchlistDtos;
import com.zti.stockwatcher.events.TrackEvent;
import com.zti.stockwatcher.exception.ApiException;
import com.zti.stockwatcher.model.User;
import com.zti.stockwatcher.model.WatchlistItem;
import com.zti.stockwatcher.repository.WatchlistItemRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Logika biznesowa watchlisty użytkownika:
// pobieranie listy, dodawanie pozycji i usuwanie pozycji.
@Service
public class WatchlistService {
    private final WatchlistItemRepository watchlistItemRepository;

    public WatchlistService(WatchlistItemRepository watchlistItemRepository) {
        this.watchlistItemRepository = watchlistItemRepository;
    }

    public WatchlistDtos.WatchlistResponse getWatchlist(User user) {
        List<WatchlistDtos.WatchlistItemResponse> items = watchlistItemRepository.findByUserId(user.getId()).stream()
                .map(item -> new WatchlistDtos.WatchlistItemResponse(
                        item.getSymbol(),
                        item.getCompanyName(),
                        item.getCreatedAt()
                ))
                .toList();
        return new WatchlistDtos.WatchlistResponse(items);
    }

    @TrackEvent("watchlist.add")
    @Transactional
    public WatchlistDtos.WatchlistItemResponse add(User user, WatchlistDtos.AddWatchlistItemRequest request) {
        String symbol = request.symbol().trim().toUpperCase();
        if (watchlistItemRepository.findByUserIdAndSymbol(user.getId(), symbol).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Symbol is already in watchlist");
        }
        WatchlistItem item = new WatchlistItem();
        item.setUser(user);
        item.setSymbol(symbol);
        item.setCompanyName(request.companyName().trim());
        WatchlistItem saved = watchlistItemRepository.save(item);
        return new WatchlistDtos.WatchlistItemResponse(saved.getSymbol(), saved.getCompanyName(), saved.getCreatedAt());
    }

    @TrackEvent("watchlist.remove")
    @Transactional
    public void remove(User user, String symbol) {
        watchlistItemRepository.deleteByUserIdAndSymbol(user.getId(), symbol.trim().toUpperCase());
    }
}
