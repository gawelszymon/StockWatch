package com.zti.stockwatcher.exception;

import org.springframework.http.HttpStatus;

// Własny wyjątek aplikacyjny dla API:
// niesie jednocześnie komunikat błędu i kod HTTP do zwrócenia klientowi.
public class ApiException extends RuntimeException {
    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
