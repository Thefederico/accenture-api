package com.accenture.franchise.errores;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.server.ServerWebInputException;

import com.accenture.franchise.config.AppLogger;

import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(WebExchangeBindException.class)
	public ResponseEntity<ApiErrorResponse> handleValidation(WebExchangeBindException ex) {
		Map<String, String> details = new LinkedHashMap<>();
		for (FieldError error : ex.getBindingResult().getFieldErrors()) {
			details.putIfAbsent(error.getField(), error.getDefaultMessage());
		}
		return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", details);
	}

	@ExceptionHandler(HandlerMethodValidationException.class)
	public ResponseEntity<ApiErrorResponse> handleMethodValidation(HandlerMethodValidationException ex) {
		Map<String, String> details = new LinkedHashMap<>();
		ex.getParameterValidationResults().forEach(result -> {
			String paramName = result.getMethodParameter().getParameterName();
			String fallbackKey = paramName != null ? paramName : "parameter";
			result.getResolvableErrors().forEach(error -> {
				String key = error instanceof FieldError fieldError
						? fieldError.getField()
						: fallbackKey;
				details.putIfAbsent(key, error.getDefaultMessage());
			});
		});
		return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", details);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ApiErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
		Map<String, String> details = new LinkedHashMap<>();
		ex.getConstraintViolations().forEach(violation ->
				details.putIfAbsent(violation.getPropertyPath().toString(), violation.getMessage()));
		return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", details);
	}

	@ExceptionHandler(ServerWebInputException.class)
	public ResponseEntity<ApiErrorResponse> handleBadInput(ServerWebInputException ex) {
		String message = ex.getReason() != null ? ex.getReason() : "Invalid request input";
		return buildResponse(HttpStatus.BAD_REQUEST, message, Map.of());
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ApiErrorResponse> handleNotFound(ResourceNotFoundException ex) {
		return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), Map.of());
	}

	@ExceptionHandler(DuplicateResourceException.class)
	public ResponseEntity<ApiErrorResponse> handleDuplicate(DuplicateResourceException ex) {
		return buildResponse(HttpStatus.CONFLICT, ex.getMessage(), Map.of());
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ApiErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex) {
		return buildResponse(HttpStatus.CONFLICT, "Database integrity constraint violated", Map.of());
	}

	private ResponseEntity<ApiErrorResponse> buildResponse(
			HttpStatus status,
			String message,
			Map<String, String> details
	) {
		AppLogger.warn(
				GlobalExceptionHandler.class,
				"HTTP {} ({}): {} details={}",
				status.value(),
				status.getReasonPhrase(),
				message,
				details);
		return ResponseEntity.status(status)
				.body(ApiErrorResponse.of(status.value(), status.getReasonPhrase(), message, details));
	}
}
