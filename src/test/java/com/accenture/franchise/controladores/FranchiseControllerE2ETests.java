package com.accenture.franchise.controladores;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.web.reactive.server.WebTestClient;

import com.accenture.franchise.dtos.FranchiseRequest;
import com.accenture.franchise.dtos.FranchiseResponse;
import com.accenture.franchise.dtos.PageResponse;
import com.accenture.franchise.dtos.UpdateNameRequest;
import com.accenture.franchise.errores.ApiErrorResponse;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class FranchiseControllerE2ETests {

	@LocalServerPort
	private int port;

	@Autowired
	private DatabaseClient databaseClient;

	private WebTestClient webTestClient;
	private final List<Long> createdIds = new ArrayList<>();

	@BeforeEach
	void setUp() {
		webTestClient = WebTestClient.bindToServer()
				.baseUrl("http://localhost:" + port)
				.build();
	}

	@AfterEach
	void cleanUp() {
		for (Long id : createdIds) {
			databaseClient.sql("DELETE FROM franchises WHERE id = :id")
					.bind("id", id)
					.fetch()
					.rowsUpdated()
					.block();
		}
		createdIds.clear();
	}

	@Test
	void createListAndUpdateFranchiseEndToEnd() {
		String rawName = "  E2E Franchise " + UUID.randomUUID() + "  ";
		String cleanName = rawName.trim();

		FranchiseResponse created = webTestClient.post()
				.uri("/api/v1/franchises")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new FranchiseRequest(rawName))
				.exchange()
				.expectStatus().isCreated()
				.expectBody(FranchiseResponse.class)
				.returnResult()
				.getResponseBody();

		assertThat(created).isNotNull();
		assertThat(created.id()).isPositive();
		assertThat(created.name()).isEqualTo(cleanName);
		assertThat(created.createdAt()).isNotNull();
		assertThat(created.updatedAt()).isNotNull();
		createdIds.add(created.id());

		PageResponse<FranchiseResponse> page = webTestClient.get()
				.uri("/api/v1/franchises?offset=0&limit=50")
				.exchange()
				.expectStatus().isOk()
				.expectBody(new ParameterizedTypeReference<PageResponse<FranchiseResponse>>() {})
				.returnResult()
				.getResponseBody();

		assertThat(page).isNotNull();
		assertThat(page.offset()).isZero();
		assertThat(page.limit()).isEqualTo(50);
		assertThat(page.total()).isGreaterThanOrEqualTo(1);
		assertThat(page.items())
				.extracting(FranchiseResponse::id)
				.contains(created.id());

		String renamed = "E2E Renamed " + UUID.randomUUID();
		FranchiseResponse updated = webTestClient.patch()
				.uri("/api/v1/franchises/{id}/name", created.id())
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new UpdateNameRequest("  " + renamed + "  "))
				.exchange()
				.expectStatus().isOk()
				.expectBody(FranchiseResponse.class)
				.returnResult()
				.getResponseBody();

		assertThat(updated).isNotNull();
		assertThat(updated.id()).isEqualTo(created.id());
		assertThat(updated.name()).isEqualTo(renamed);
	}

	@Test
	void returnsConflictOnDuplicateFranchiseName() {
		String uniqueName = "E2E Dup " + UUID.randomUUID();

		FranchiseResponse created = webTestClient.post()
				.uri("/api/v1/franchises")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new FranchiseRequest(uniqueName))
				.exchange()
				.expectStatus().isCreated()
				.expectBody(FranchiseResponse.class)
				.returnResult()
				.getResponseBody();

		assertThat(created).isNotNull();
		createdIds.add(created.id());

		ApiErrorResponse conflict = webTestClient.post()
				.uri("/api/v1/franchises")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new FranchiseRequest(uniqueName))
				.exchange()
				.expectStatus().isEqualTo(409)
				.expectBody(ApiErrorResponse.class)
				.returnResult()
				.getResponseBody();

		assertThat(conflict).isNotNull();
		assertThat(conflict.status()).isEqualTo(409);
		assertThat(conflict.message()).contains(uniqueName);
	}

	@Test
	void returnsConflictWhenUpdatingToExistingFranchiseName() {
		String firstName = "E2E First " + UUID.randomUUID();
		String secondName = "E2E Second " + UUID.randomUUID();

		FranchiseResponse first = webTestClient.post()
				.uri("/api/v1/franchises")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new FranchiseRequest(firstName))
				.exchange()
				.expectStatus().isCreated()
				.expectBody(FranchiseResponse.class)
				.returnResult()
				.getResponseBody();
		FranchiseResponse second = webTestClient.post()
				.uri("/api/v1/franchises")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new FranchiseRequest(secondName))
				.exchange()
				.expectStatus().isCreated()
				.expectBody(FranchiseResponse.class)
				.returnResult()
				.getResponseBody();

		assertThat(first).isNotNull();
		assertThat(second).isNotNull();
		createdIds.add(first.id());
		createdIds.add(second.id());

		ApiErrorResponse conflict = webTestClient.patch()
				.uri("/api/v1/franchises/{id}/name", second.id())
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new UpdateNameRequest(firstName))
				.exchange()
				.expectStatus().isEqualTo(409)
				.expectBody(ApiErrorResponse.class)
				.returnResult()
				.getResponseBody();

		assertThat(conflict).isNotNull();
		assertThat(conflict.status()).isEqualTo(409);
		assertThat(conflict.message()).contains(firstName);
	}

	@Test
	void returnsBadRequestForBlankNameAndNotFoundForMissingFranchise() {
		ApiErrorResponse badRequest = webTestClient.post()
				.uri("/api/v1/franchises")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new FranchiseRequest("   "))
				.exchange()
				.expectStatus().isBadRequest()
				.expectBody(ApiErrorResponse.class)
				.returnResult()
				.getResponseBody();

		assertThat(badRequest).isNotNull();
		assertThat(badRequest.status()).isEqualTo(400);
		assertThat(badRequest.details()).containsKey("name");

		ApiErrorResponse notFound = webTestClient.patch()
				.uri("/api/v1/franchises/{id}/name", 999999999L)
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new UpdateNameRequest("Valid Name"))
				.exchange()
				.expectStatus().isNotFound()
				.expectBody(ApiErrorResponse.class)
				.returnResult()
				.getResponseBody();

		assertThat(notFound).isNotNull();
		assertThat(notFound.status()).isEqualTo(404);
		assertThat(notFound.message()).contains("999999999");
	}
}
