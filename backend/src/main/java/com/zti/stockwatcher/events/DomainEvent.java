package com.zti.stockwatcher.events;

import java.time.OffsetDateTime;

// Prosty model zdarzenia domenowego publikowanego przez AOP:
// nazwa operacji, status, komunikat i czas wykonania.
public record DomainEvent(
        String name,
        boolean success,
        String message,
        OffsetDateTime timestamp
) {
}
