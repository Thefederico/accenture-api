package com.accenture.franchise.errores;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(
		int status,
		String error,
		String message,
		Map<String, String> details,
		Instant timestamp
) {

	public static ApiErrorResponse of(int status, String error, String message) {
		return new ApiErrorResponse(status, error, message, Map.of(), Instant.now());
	}

	public static ApiErrorResponse of(int status, String error, String message, Map<String, String> details) {
		return new ApiErrorResponse(status, error, message, details, Instant.now());
	}
}
