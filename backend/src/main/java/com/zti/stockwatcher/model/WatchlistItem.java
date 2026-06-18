package com.zti.stockwatcher.model;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

// Encja JPA pojedynczej pozycji watchlisty.
// Łączy się relacją ManyToOne z użytkownikiem i ma unikalność (user_id, symbol).
@Entity
@Table(
        name = "watchlist_items",
        uniqueConstraints = @UniqueConstraint(name = "uq_user_symbol", columnNames = {"user_id", "symbol"})
)
public class WatchlistItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 16)
    private String symbol;

    @Column(nullable = false, length = 255)
    private String companyName;

    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
