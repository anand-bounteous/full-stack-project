package com.insurance.common.api;

import java.time.Instant;

/** Uniform error body returned by every service in the platform. */
public record ApiError(String code, String message, String correlationId, Instant timestamp) {
}
