package com.accenture.franchise.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;

import com.accenture.franchise.dtos.BranchRequest;
import com.accenture.franchise.dtos.BranchResponse;
import com.accenture.franchise.dtos.FranchiseRequest;
import com.accenture.franchise.dtos.FranchiseResponse;
import com.accenture.franchise.dtos.PageResponse;
import com.accenture.franchise.dtos.ProductRequest;
import com.accenture.franchise.dtos.ProductResponse;
import com.accenture.franchise.dtos.UpdateNameRequest;
import com.accenture.franchise.dtos.UpdateStockRequest;
import com.accenture.franchise.errores.ApiErrorResponse;

@DisplayName("ProductController E2E")
class ProductControllerE2ETests extends E2ETestTemplate {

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

	private BranchResponse createBranch(Long franchiseId) {
		BranchResponse branch = webTestClient.post()
				.uri("/api/v1/franchises/{franchiseId}/branches", franchiseId)
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new BranchRequest("E2E Branch " + UUID.randomUUID()))
				.exchange()
				.expectStatus().isCreated()
				.expectBody(BranchResponse.class)
				.returnResult()
				.getResponseBody();

		assertThat(branch).isNotNull();
		return branch;
	}

	private ProductResponse createProduct(Long branchId, String name, Integer stock) {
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

	@Nested
	@DisplayName("POST /api/v1/branches/{branchId}/products")
	class AddProductToBranch {

		@Test
		@DisplayName("crea el producto, normaliza el nombre y devuelve 201")
		void createsProduct() {
			FranchiseResponse franchise = createFranchise();
			BranchResponse branch = createBranch(franchise.id());
			String rawName = "  E2E Product " + UUID.randomUUID() + "  ";
			String cleanName = rawName.trim();

			ProductResponse created = createProduct(branch.id(), rawName, 25);

			assertThat(created.id()).isPositive();
			assertThat(created.branchId()).isEqualTo(branch.id());
			assertThat(created.name()).isEqualTo(cleanName);
			assertThat(created.stock()).isEqualTo(25);
			assertThat(created.createdAt()).isNotNull();
			assertThat(created.updatedAt()).isNotNull();
		}

		@Test
		@DisplayName("devuelve 409 si ya existe un producto con el mismo nombre en la sucursal")
		void returnsConflictOnDuplicateName() {
			FranchiseResponse franchise = createFranchise();
			BranchResponse branch = createBranch(franchise.id());
			String uniqueName = "E2E Dup Product " + UUID.randomUUID();
			createProduct(branch.id(), uniqueName, 10);

			ApiErrorResponse conflict = webTestClient.post()
					.uri("/api/v1/branches/{branchId}/products", branch.id())
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(new ProductRequest(uniqueName, 5))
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
		@DisplayName("devuelve 404 si la sucursal no existe")
		void returnsNotFoundWhenBranchMissing() {
			ApiErrorResponse notFound = webTestClient.post()
					.uri("/api/v1/branches/{branchId}/products", 999999L)
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(new ProductRequest("Producto Inexistente", 10))
					.exchange()
					.expectStatus().isNotFound()
					.expectBody(ApiErrorResponse.class)
					.returnResult()
					.getResponseBody();

			assertThat(notFound).isNotNull();
			assertThat(notFound.status()).isEqualTo(404);
		}

		@Test
		@DisplayName("devuelve 400 si el stock es negativo o el nombre está en blanco")
		void returnsBadRequestOnInvalidPayload() {
			FranchiseResponse franchise = createFranchise();
			BranchResponse branch = createBranch(franchise.id());

			ApiErrorResponse badRequest = webTestClient.post()
					.uri("/api/v1/branches/{branchId}/products", branch.id())
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(new ProductRequest("   ", -1))
					.exchange()
					.expectStatus().isBadRequest()
					.expectBody(ApiErrorResponse.class)
					.returnResult()
					.getResponseBody();

			assertThat(badRequest).isNotNull();
			assertThat(badRequest.status()).isEqualTo(400);
		}
	}

	@Nested
	@DisplayName("GET /api/v1/branches/{branchId}/products")
	class ListProductsByBranch {

		@Test
		@DisplayName("lista productos filtrando por nombre y paginando")
		void listsFilteredAndPaginatedProducts() {
			FranchiseResponse franchise = createFranchise();
			BranchResponse branch = createBranch(franchise.id());
			String token = UUID.randomUUID().toString();
			createProduct(branch.id(), "E2E Burger " + token, 10);
			createProduct(branch.id(), "E2E Fries " + token, 20);

			PageResponse<ProductResponse> page = webTestClient.get()
					.uri(uriBuilder -> uriBuilder
							.path("/api/v1/branches/{branchId}/products")
							.queryParam("name", "Burger")
							.queryParam("offset", 0)
							.queryParam("limit", 10)
							.build(branch.id()))
					.exchange()
					.expectStatus().isOk()
					.expectBody(new ParameterizedTypeReference<PageResponse<ProductResponse>>() {})
					.returnResult()
					.getResponseBody();

			assertThat(page).isNotNull();
			assertThat(page.total()).isEqualTo(1L);
			assertThat(page.offset()).isEqualTo(0);
			assertThat(page.limit()).isEqualTo(10);
			assertThat(page.items()).hasSize(1);
			assertThat(page.items().get(0).name()).contains("Burger");
		}

		@Test
		@DisplayName("devuelve 404 si la sucursal no existe")
		void returnsNotFoundWhenBranchMissing() {
			ApiErrorResponse notFound = webTestClient.get()
					.uri("/api/v1/branches/{branchId}/products", 999999L)
					.exchange()
					.expectStatus().isNotFound()
					.expectBody(ApiErrorResponse.class)
					.returnResult()
					.getResponseBody();

			assertThat(notFound).isNotNull();
			assertThat(notFound.status()).isEqualTo(404);
		}
	}

	@Nested
	@DisplayName("DELETE /api/v1/branches/{branchId}/products/{productId}")
	class RemoveProductFromBranch {

		@Test
		@DisplayName("elimina el producto de la sucursal y devuelve 204")
		void deletesProductFromBranch() {
			FranchiseResponse franchise = createFranchise();
			BranchResponse branch = createBranch(franchise.id());
			ProductResponse product = createProduct(branch.id(), "E2E Temp " + UUID.randomUUID(), 12);

			webTestClient.delete()
					.uri("/api/v1/branches/{branchId}/products/{productId}", branch.id(), product.id())
					.exchange()
					.expectStatus().isNoContent()
					.expectBody().isEmpty();

			PageResponse<ProductResponse> afterDelete = webTestClient.get()
					.uri("/api/v1/branches/{branchId}/products", branch.id())
					.exchange()
					.expectStatus().isOk()
					.expectBody(new ParameterizedTypeReference<PageResponse<ProductResponse>>() {})
					.returnResult()
					.getResponseBody();

			assertThat(afterDelete).isNotNull();
			assertThat(afterDelete.items()).isEmpty();
		}

		@Test
		@DisplayName("devuelve 404 si el producto no existe en la sucursal")
		void returnsNotFoundWhenProductMissing() {
			FranchiseResponse franchise = createFranchise();
			BranchResponse branch = createBranch(franchise.id());

			ApiErrorResponse notFound = webTestClient.delete()
					.uri("/api/v1/branches/{branchId}/products/{productId}", branch.id(), 999999L)
					.exchange()
					.expectStatus().isNotFound()
					.expectBody(ApiErrorResponse.class)
					.returnResult()
					.getResponseBody();

			assertThat(notFound).isNotNull();
			assertThat(notFound.status()).isEqualTo(404);
		}

		@Test
		@DisplayName("devuelve 404 si el producto pertenece a otra sucursal y no lo elimina")
		void returnsNotFoundWhenProductBelongsToAnotherBranch() {
			FranchiseResponse franchise = createFranchise();
			BranchResponse branchA = createBranch(franchise.id());
			BranchResponse branchB = createBranch(franchise.id());
			ProductResponse productInA = createProduct(branchA.id(), "E2E BranchA Prod " + UUID.randomUUID(), 15);

			ApiErrorResponse notFound = webTestClient.delete()
					.uri("/api/v1/branches/{branchId}/products/{productId}", branchB.id(), productInA.id())
					.exchange()
					.expectStatus().isNotFound()
					.expectBody(ApiErrorResponse.class)
					.returnResult()
					.getResponseBody();

			assertThat(notFound).isNotNull();
			assertThat(notFound.status()).isEqualTo(404);

			PageResponse<ProductResponse> branchAProducts = webTestClient.get()
					.uri("/api/v1/branches/{branchId}/products", branchA.id())
					.exchange()
					.expectStatus().isOk()
					.expectBody(new ParameterizedTypeReference<PageResponse<ProductResponse>>() {})
					.returnResult()
					.getResponseBody();

			assertThat(branchAProducts).isNotNull();
			assertThat(branchAProducts.items())
					.extracting(ProductResponse::id)
					.contains(productInA.id());
		}
	}

	@Nested
	@DisplayName("PATCH /api/v1/products/{productId}/stock")
	class UpdateProductStock {

		@Test
		@DisplayName("actualiza el stock del producto y devuelve 200")
		void updatesProductStock() {
			FranchiseResponse franchise = createFranchise();
			BranchResponse branch = createBranch(franchise.id());
			ProductResponse product = createProduct(branch.id(), "E2E Stock " + UUID.randomUUID(), 10);

			ProductResponse updated = webTestClient.patch()
					.uri("/api/v1/products/{productId}/stock", product.id())
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(new UpdateStockRequest(75))
					.exchange()
					.expectStatus().isOk()
					.expectBody(ProductResponse.class)
					.returnResult()
					.getResponseBody();

			assertThat(updated).isNotNull();
			assertThat(updated.id()).isEqualTo(product.id());
			assertThat(updated.stock()).isEqualTo(75);
		}

		@Test
		@DisplayName("devuelve 404 si el producto no existe")
		void returnsNotFoundWhenProductMissing() {
			ApiErrorResponse notFound = webTestClient.patch()
					.uri("/api/v1/products/{productId}/stock", 999999L)
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(new UpdateStockRequest(50))
					.exchange()
					.expectStatus().isNotFound()
					.expectBody(ApiErrorResponse.class)
					.returnResult()
					.getResponseBody();

			assertThat(notFound).isNotNull();
			assertThat(notFound.status()).isEqualTo(404);
		}

		@Test
		@DisplayName("devuelve 400 si el stock es negativo")
		void returnsBadRequestWhenStockNegative() {
			FranchiseResponse franchise = createFranchise();
			BranchResponse branch = createBranch(franchise.id());
			ProductResponse product = createProduct(branch.id(), "E2E Stock Invalid " + UUID.randomUUID(), 10);

			ApiErrorResponse badRequest = webTestClient.patch()
					.uri("/api/v1/products/{productId}/stock", product.id())
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(new UpdateStockRequest(-5))
					.exchange()
					.expectStatus().isBadRequest()
					.expectBody(ApiErrorResponse.class)
					.returnResult()
					.getResponseBody();

			assertThat(badRequest).isNotNull();
			assertThat(badRequest.status()).isEqualTo(400);
		}
	}

	@Nested
	@DisplayName("PATCH /api/v1/products/{productId}/name")
	class UpdateProductName {

		@Test
		@DisplayName("actualiza el nombre del producto y devuelve 200")
		void updatesProductName() {
			FranchiseResponse franchise = createFranchise();
			BranchResponse branch = createBranch(franchise.id());
			ProductResponse product = createProduct(branch.id(), "E2E Name Old " + UUID.randomUUID(), 10);
			String newName = "E2E Name New " + UUID.randomUUID();

			ProductResponse updated = webTestClient.patch()
					.uri("/api/v1/products/{productId}/name", product.id())
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(new UpdateNameRequest("  " + newName + "  "))
					.exchange()
					.expectStatus().isOk()
					.expectBody(ProductResponse.class)
					.returnResult()
					.getResponseBody();

			assertThat(updated).isNotNull();
			assertThat(updated.id()).isEqualTo(product.id());
			assertThat(updated.name()).isEqualTo(newName);
		}

		@Test
		@DisplayName("devuelve 409 si ya existe otro producto con ese nombre en la sucursal")
		void returnsConflictOnDuplicateName() {
			FranchiseResponse franchise = createFranchise();
			BranchResponse branch = createBranch(franchise.id());
			String existingName = "E2E Existing " + UUID.randomUUID();
			createProduct(branch.id(), existingName, 10);
			ProductResponse second = createProduct(branch.id(), "E2E Second " + UUID.randomUUID(), 15);

			ApiErrorResponse conflict = webTestClient.patch()
					.uri("/api/v1/products/{productId}/name", second.id())
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(new UpdateNameRequest(existingName))
					.exchange()
					.expectStatus().isEqualTo(409)
					.expectBody(ApiErrorResponse.class)
					.returnResult()
					.getResponseBody();

			assertThat(conflict).isNotNull();
			assertThat(conflict.status()).isEqualTo(409);
		}

		@Test
		@DisplayName("devuelve 404 si el producto no existe")
		void returnsNotFoundWhenProductMissing() {
			ApiErrorResponse notFound = webTestClient.patch()
					.uri("/api/v1/products/{productId}/name", 999999L)
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(new UpdateNameRequest("Nuevo Nombre"))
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
