package com.accenture.franchise.errores;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ServerWebInputException;

class GlobalExceptionHandlerTests {

	private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

	@Test
	void returnsNotFoundForResourceNotFoundException() {
		ResponseEntity<ApiErrorResponse> response =
				handler.handleNotFound(new ResourceNotFoundException("Franchise not found"));

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
		assertThat(response.getBody()).isNotNull();
		assertThat(response.getBody().status()).isEqualTo(404);
		assertThat(response.getBody().message()).isEqualTo("Franchise not found");
	}

	@Test
	void returnsConflictForDuplicateAndIntegrityErrors() {
		ResponseEntity<ApiErrorResponse> duplicate =
				handler.handleDuplicate(new DuplicateResourceException("Franchise already exists"));
		ResponseEntity<ApiErrorResponse> integrity =
				handler.handleDataIntegrity(new DataIntegrityViolationException("unique_violation"));

		assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
		assertThat(duplicate.getBody().message()).isEqualTo("Franchise already exists");
		assertThat(integrity.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
		assertThat(integrity.getBody().message()).isEqualTo("Database integrity constraint violated");
	}

	@Test
	void returnsBadRequestForMalformedInput() {
		ResponseEntity<ApiErrorResponse> response =
				handler.handleBadInput(new ServerWebInputException("Type mismatch"));

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(response.getBody()).isNotNull();
		assertThat(response.getBody().status()).isEqualTo(400);
	}
}
