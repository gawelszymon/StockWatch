package com.zti.stockwatcher.repository;

import com.zti.stockwatcher.model.WatchlistItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// Repozytorium JPA dla pozycji watchlisty.
// Metody są nazwane tak, by Spring Data automatycznie generował zapytania SQL.
public interface WatchlistItemRepository extends JpaRepository<WatchlistItem, Long> {
    List<WatchlistItem> findByUserId(Long userId);

    Optional<WatchlistItem> findByUserIdAndSymbol(Long userId, String symbol);

    void deleteByUserIdAndSymbol(Long userId, String symbol);
}
