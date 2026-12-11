package com.accenture.franchise.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;

import com.accenture.franchise.dtos.BranchRequest;
import com.accenture.franchise.dtos.BranchResponse;
import com.accenture.franchise.dtos.BranchTopProductResponse;
import com.accenture.franchise.dtos.FranchiseRequest;
import com.accenture.franchise.dtos.FranchiseResponse;
import com.accenture.franchise.dtos.PageResponse;
import com.accenture.franchise.dtos.ProductRequest;
import com.accenture.franchise.dtos.ProductResponse;
import com.accenture.franchise.dtos.UpdateNameRequest;
import com.accenture.franchise.errores.ApiErrorResponse;

@DisplayName("FranchiseController E2E")
class FranchiseControllerE2ETests extends E2ETestTemplate {

	private FranchiseResponse createFranchise(String name) {
		FranchiseResponse created = webTestClient.post()
				.uri("/api/v1/franchises")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new FranchiseRequest(name))
				.exchange()
				.expectStatus().isCreated()
				.expectBody(FranchiseResponse.class)
				.returnResult()
				.getResponseBody();

		assertThat(created).isNotNull();
		createdFranchiseIds.add(created.id());
		return created;
	}

	@Nested
	@DisplayName("POST /api/v1/franchises")
	class CreateFranchise {

		@Test
		@DisplayName("crea la franquicia, normaliza el nombre y devuelve 201")
		void createsFranchise() {
			String rawName = "  E2E Franchise " + UUID.randomUUID() + "  ";
			String cleanName = rawName.trim();

			FranchiseResponse created = createFranchise(rawName);

			assertThat(created.id()).isPositive();
			assertThat(created.name()).isEqualTo(cleanName);
			assertThat(created.createdAt()).isNotNull();
			assertThat(created.updatedAt()).isNotNull();
		}

		@Test
		@DisplayName("devuelve 409 si ya existe una franquicia con el mismo nombre")
		void returnsConflictOnDuplicateName() {
			String uniqueName = "E2E Dup " + UUID.randomUUID();
			createFranchise(uniqueName);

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
		@DisplayName("devuelve 400 si el nombre está vacío")
		void returnsBadRequestOnEmptyName() {
			ApiErrorResponse badRequest = webTestClient.post()
					.uri("/api/v1/franchises")
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(new FranchiseRequest(""))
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
		@DisplayName("devuelve 400 si el nombre está en blanco")
		void returnsBadRequestOnBlankName() {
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
		}
	}

	@Nested
	@DisplayName("GET /api/v1/franchises")
	class ListFranchises {

		@Test
		@DisplayName("lista las franquicias paginadas")
		void listsFranchises() {
			FranchiseResponse created = createFranchise("E2E List " + UUID.randomUUID());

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
		}

		@Test
		@DisplayName("devuelve 400 si offset es negativo o limit supera el rango")
		void returnsBadRequestOnInvalidPagination() {
			ApiErrorResponse badOffset = webTestClient.get()
					.uri("/api/v1/franchises?offset=-1&limit=20")
					.exchange()
					.expectStatus().isBadRequest()
					.expectBody(ApiErrorResponse.class)
					.returnResult()
					.getResponseBody();

			assertThat(badOffset).isNotNull();
			assertThat(badOffset.status()).isEqualTo(400);
			assertThat(badOffset.details()).containsKey("offset");
		}
	}

	@Nested
	@DisplayName("GET /api/v1/franchises/{franchiseId}")
	class GetFranchiseDetails {

		@Test
		@DisplayName("devuelve 400 si franchiseId no es positivo o no es numérico")
		void returnsBadRequestOnInvalidFranchiseId() {
			ApiErrorResponse nonPositive = webTestClient.get()
					.uri("/api/v1/franchises/{franchiseId}", 0)
					.exchange()
					.expectStatus().isBadRequest()
					.expectBody(ApiErrorResponse.class)
					.returnResult()
					.getResponseBody();

			assertThat(nonPositive).isNotNull();
			assertThat(nonPositive.status()).isEqualTo(400);
			assertThat(nonPositive.details()).containsKey("franchiseId");

			ApiErrorResponse nonNumeric = webTestClient.get()
					.uri("/api/v1/franchises/{franchiseId}", "abc")
					.exchange()
					.expectStatus().isBadRequest()
					.expectBody(ApiErrorResponse.class)
					.returnResult()
					.getResponseBody();

			assertThat(nonNumeric).isNotNull();
			assertThat(nonNumeric.status()).isEqualTo(400);
		}
	}

	@Nested
	@DisplayName("PATCH /api/v1/franchises/{id}/name")
	class UpdateFranchiseName {

		@Test
		@DisplayName("actualiza el nombre de la franquicia y lo normaliza")
		void updatesName() {
			FranchiseResponse created = createFranchise("E2E Before " + UUID.randomUUID());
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
		@DisplayName("devuelve 409 si el nuevo nombre ya existe")
		void returnsConflictOnDuplicateName() {
			String firstName = "E2E First " + UUID.randomUUID();
			String secondName = "E2E Second " + UUID.randomUUID();
			createFranchise(firstName);
			FranchiseResponse second = createFranchise(secondName);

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
		@DisplayName("devuelve 404 cuando la franquicia no existe")
		void returnsNotFound() {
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

	@Nested
	@DisplayName("GET /api/v1/franchises/{franchiseId}/top-stock-products")
	class TopStockProducts {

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

		private ProductResponse createProduct(Long branchId, String name, int stock) {
			ProductResponse product = webTestClient.post()
					.uri("/api/v1/branches/{branchId}/products", branchId)
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(new ProductRequest(name, stock))
					.exchange()
					.expectStatus().isCreated()
					.expectBody(ProductResponse.class)
					.returnResult()
					.getResponseBody();
			assertThat(product).isNotNull();
			return product;
		}

		@Test
		@DisplayName("retorna el producto con mayor stock por cada sucursal de la franquicia")
		void returnsTopStockProductPerBranch() {
			FranchiseResponse franchise = createFranchise("E2E Top Franchise " + UUID.randomUUID());
			BranchResponse branchA = createBranch(franchise.id(), "Sucursal A " + UUID.randomUUID());
			BranchResponse branchB = createBranch(franchise.id(), "Sucursal B " + UUID.randomUUID());

			createProduct(branchA.id(), "Prod A1", 10);
			ProductResponse topA = createProduct(branchA.id(), "Prod A2 Top", 95);
			ProductResponse topB = createProduct(branchB.id(), "Prod B1 Top", 120);
			createProduct(branchB.id(), "Prod B2", 40);

			List<BranchTopProductResponse> result = webTestClient.get()
					.uri("/api/v1/franchises/{franchiseId}/top-stock-products", franchise.id())
					.exchange()
					.expectStatus().isOk()
					.expectBody(new ParameterizedTypeReference<List<BranchTopProductResponse>>() {})
					.returnResult()
					.getResponseBody();

			assertThat(result).isNotNull().hasSize(2);
			assertThat(result).containsExactly(
					new BranchTopProductResponse(branchA.id(), branchA.name(), topA.id(), topA.name(), 95),
					new BranchTopProductResponse(branchB.id(), branchB.name(), topB.id(), topB.name(), 120)
			);
		}

		@Test
		@DisplayName("en empate de stock máximo retorna un producto por sucursal eligiendo el de menor id")
		void returnsSingleTopProductUsingLowestIdOnTie() {
			FranchiseResponse franchise = createFranchise("E2E Tie Franchise " + UUID.randomUUID());
			BranchResponse branch = createBranch(franchise.id(), "Sucursal Empate " + UUID.randomUUID());

			ProductResponse firstTie = createProduct(branch.id(), "Prod Empate 1", 80);
			createProduct(branch.id(), "Prod Empate 2", 80);
			createProduct(branch.id(), "Prod Menor", 20);

			List<BranchTopProductResponse> result = webTestClient.get()
					.uri("/api/v1/franchises/{franchiseId}/top-stock-products", franchise.id())
					.exchange()
					.expectStatus().isOk()
					.expectBody(new ParameterizedTypeReference<List<BranchTopProductResponse>>() {})
					.returnResult()
					.getResponseBody();

			assertThat(result).isNotNull().containsExactly(
					new BranchTopProductResponse(branch.id(), branch.name(), firstTie.id(), firstTie.name(), 80)
			);
		}

		@Test
		@DisplayName("omite las sucursales que no tienen productos")
		void omitsBranchesWithoutProducts() {
			FranchiseResponse franchise = createFranchise("E2E EmptyBranch Franchise " + UUID.randomUUID());
			BranchResponse branchWithProduct = createBranch(franchise.id(), "Sucursal Con Producto " + UUID.randomUUID());
			createBranch(franchise.id(), "Sucursal Sin Productos " + UUID.randomUUID());

			ProductResponse product = createProduct(branchWithProduct.id(), "Unico Prod", 50);

			List<BranchTopProductResponse> result = webTestClient.get()
					.uri("/api/v1/franchises/{franchiseId}/top-stock-products", franchise.id())
					.exchange()
					.expectStatus().isOk()
					.expectBody(new ParameterizedTypeReference<List<BranchTopProductResponse>>() {})
					.returnResult()
					.getResponseBody();

			assertThat(result).isNotNull().containsExactly(
					new BranchTopProductResponse(
							branchWithProduct.id(),
							branchWithProduct.name(),
							product.id(),
							product.name(),
							50)
			);
		}

		@Test
		@DisplayName("devuelve 404 si la franquicia no existe")
		void returnsNotFoundWhenFranchiseMissing() {
			ApiErrorResponse notFound = webTestClient.get()
					.uri("/api/v1/franchises/{franchiseId}/top-stock-products", 999999999L)
					.exchange()
					.expectStatus().isNotFound()
					.expectBody(ApiErrorResponse.class)
					.returnResult()
					.getResponseBody();

			assertThat(notFound).isNotNull();
			assertThat(notFound.status()).isEqualTo(404);
		}
	}
}
