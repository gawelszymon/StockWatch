package com.zti.stockwatcher;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// @SpringBootApplication uruchamia auto-konfigurację, skanowanie komponentów
// (controllers/services/repositories) i wstrzykiwanie zależności między klasami.
@SpringBootApplication
// Główny punkt startowy backendu: uruchamia kontekst Spring Boot i całą aplikację.
public class StockWatcherApplication {
    public static void main(String[] args) {
        SpringApplication.run(StockWatcherApplication.class, args);
    }
}
