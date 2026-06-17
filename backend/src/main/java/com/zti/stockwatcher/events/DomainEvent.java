package com.zti.stockwatcher.events;

import java.time.OffsetDateTime;

public record DomainEvent(
        String name,
        boolean success,
        String message,
        OffsetDateTime timestamp
) {
}
