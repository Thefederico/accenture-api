package com.accenture.franchise.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;

import com.accenture.franchise.dtos.BranchDetailResponse;
import com.accenture.franchise.dtos.BranchRequest;
import com.accenture.franchise.dtos.BranchResponse;
import com.accenture.franchise.dtos.FranchiseRequest;
import com.accenture.franchise.dtos.FranchiseResponse;
import com.accenture.franchise.dtos.PageResponse;
import com.accenture.franchise.dtos.UpdateNameRequest;
import com.accenture.franchise.errores.ApiErrorResponse;

@DisplayName("BranchController E2E")
class BranchControllerE2ETests extends E2ETestTemplate {

	private FranchiseResponse createFranchise() {
		FranchiseResponse franchise = webTestClient.post()
				.uri("/api/v1/franchises")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new FranchiseRequest("E2E Franchise " + UUID.randomUUID()))
				.exchange()
				.expectStatus().isCreated()
				.expectBody(FranchiseResponse.class)
				.returnResult()
				.getResponseBody();

		assertThat(franchise).isNotNull();
		createdFranchiseIds.add(franchise.id());
		return franchise;
	}

	private BranchResponse createBranch(Long franchiseId, String name) {
		BranchResponse branch = webTestClient.post()
				.uri("/api/v1/franchises/{franchiseId}/branches", franchiseId)
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new BranchRequest(name))
				.exchange()
				.expectStatus().isCreated()
				.expectBody(BranchResponse.class)
				.returnResult()
				.getResponseBody();

		assertThat(branch).isNotNull();
		return branch;
	}

	@Nested
	@DisplayName("POST /api/v1/franchises/{franchiseId}/branches")
	class AddBranchToFranchise {

		@Test
		@DisplayName("crea la sucursal, normaliza el nombre y devuelve 201")
		void createsBranch() {
			FranchiseResponse franchise = createFranchise();
			String rawName = "  E2E Branch " + UUID.randomUUID() + "  ";
			String cleanName = rawName.trim();

			BranchResponse created = createBranch(franchise.id(), rawName);

			assertThat(created.id()).isPositive();
			assertThat(created.franchiseId()).isEqualTo(franchise.id());
			assertThat(created.name()).isEqualTo(cleanName);
			assertThat(created.createdAt()).isNotNull();
			assertThat(created.updatedAt()).isNotNull();
		}

		@Test
		@DisplayName("devuelve 409 si ya existe una sucursal con el mismo nombre")
		void returnsConflictOnDuplicateName() {
			FranchiseResponse franchise = createFranchise();
			String uniqueName = "E2E Dup Branch " + UUID.randomUUID();
			createBranch(franchise.id(), uniqueName);

			ApiErrorResponse conflict = webTestClient.post()
					.uri("/api/v1/franchises/{franchiseId}/branches", franchise.id())
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(new BranchRequest(uniqueName))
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
		@DisplayName("devuelve 400 si el nombre está en blanco")
		void returnsBadRequestOnBlankName() {
			FranchiseResponse franchise = createFranchise();

			ApiErrorResponse badRequest = webTestClient.post()
					.uri("/api/v1/franchises/{franchiseId}/branches", franchise.id())
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(new BranchRequest("   "))
					.exchange()
					.expectStatus().isBadRequest()
					.expectBody(ApiErrorResponse.class)
					.returnResult()
					.getResponseBody();

			assertThat(badRequest).isNotNull();
			assertThat(badRequest.status()).isEqualTo(400);
			assertThat(badRequest.details()).containsKey("name");
		}

		@Test
		@DisplayName("devuelve 404 si la franquicia no existe")
		void returnsNotFoundWhenFranchiseMissing() {
			ApiErrorResponse notFound = webTestClient.post()
					.uri("/api/v1/franchises/{franchiseId}/branches", 999999999L)
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(new BranchRequest("Sucursal Fantasma"))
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

	@Nested
	@DisplayName("GET /api/v1/franchises/{franchiseId}/branches")
	class ListBranchesByFranchise {

		@Test
		@DisplayName("lista las sucursales paginadas de la franquicia")
		void listsBranches() {
			FranchiseResponse franchise = createFranchise();
			BranchResponse branch = createBranch(franchise.id(), "E2E List Branch " + UUID.randomUUID());

			PageResponse<BranchResponse> page = webTestClient.get()
					.uri("/api/v1/franchises/{franchiseId}/branches?offset=0&limit=20", franchise.id())
					.exchange()
					.expectStatus().isOk()
					.expectBody(new ParameterizedTypeReference<PageResponse<BranchResponse>>() {})
					.returnResult()
					.getResponseBody();

			assertThat(page).isNotNull();
			assertThat(page.offset()).isZero();
			assertThat(page.limit()).isEqualTo(20);
			assertThat(page.total()).isGreaterThanOrEqualTo(1);
			assertThat(page.items())
					.extracting(BranchResponse::id)
					.contains(branch.id());
		}
	}

	@Nested
	@DisplayName("GET /api/v1/branches/{branchId}")
	class GetBranchById {

		@Test
		@DisplayName("devuelve el detalle de la sucursal incluyendo su franquicia")
		void getsBranchWithFranchise() {
			FranchiseResponse franchise = createFranchise();
			BranchResponse branch = createBranch(franchise.id(), "E2E Detail Branch " + UUID.randomUUID());

			BranchDetailResponse detail = webTestClient.get()
					.uri("/api/v1/branches/{branchId}?includeFranchise=true", branch.id())
					.exchange()
					.expectStatus().isOk()
					.expectBody(BranchDetailResponse.class)
					.returnResult()
					.getResponseBody();

			assertThat(detail).isNotNull();
			assertThat(detail.id()).isEqualTo(branch.id());
			assertThat(detail.franchiseId()).isEqualTo(franchise.id());
			assertThat(detail.franchise()).isNotNull();
			assertThat(detail.franchise().id()).isEqualTo(franchise.id());
		}

		@Test
		@DisplayName("devuelve 404 cuando la sucursal no existe")
		void returnsNotFound() {
			ApiErrorResponse notFound = webTestClient.get()
					.uri("/api/v1/branches/{branchId}", 999999999L)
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

	@Nested
	@DisplayName("PATCH /api/v1/branches/{branchId}/name")
	class UpdateBranchName {

		@Test
		@DisplayName("actualiza el nombre de la sucursal y lo normaliza")
		void updatesName() {
			FranchiseResponse franchise = createFranchise();
			BranchResponse branch = createBranch(franchise.id(), "E2E Before " + UUID.randomUUID());
			String renamed = "E2E After " + UUID.randomUUID();

			BranchResponse updated = webTestClient.patch()
					.uri("/api/v1/branches/{branchId}/name", branch.id())
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(new UpdateNameRequest("  " + renamed + "  "))
					.exchange()
					.expectStatus().isOk()
					.expectBody(BranchResponse.class)
					.returnResult()
					.getResponseBody();

			assertThat(updated).isNotNull();
			assertThat(updated.id()).isEqualTo(branch.id());
			assertThat(updated.name()).isEqualTo(renamed);
		}

		@Test
		@DisplayName("devuelve 409 si el nuevo nombre ya existe en la franquicia")
		void returnsConflictOnDuplicateName() {
			FranchiseResponse franchise = createFranchise();
			String firstName = "E2E First Branch " + UUID.randomUUID();
			String secondName = "E2E Second Branch " + UUID.randomUUID();
			createBranch(franchise.id(), firstName);
			BranchResponse second = createBranch(franchise.id(), secondName);

			ApiErrorResponse conflict = webTestClient.patch()
					.uri("/api/v1/branches/{branchId}/name", second.id())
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
		@DisplayName("devuelve 404 cuando la sucursal no existe")
		void returnsNotFound() {
			ApiErrorResponse notFound = webTestClient.patch()
					.uri("/api/v1/branches/{branchId}/name", 999999999L)
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(new UpdateNameRequest("Nombre Valido"))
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
}
