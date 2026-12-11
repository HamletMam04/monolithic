package com.restaurant.ordermanager.api.error;

import java.time.Instant;

/** The single JSON error format of the API (NFR-6). */
public record ErrorResponse(Instant timestamp, int status, String error, String message, String path) {
}
