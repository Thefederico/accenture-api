package com.accenture.franchise.unitarias;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.accenture.franchise.dtos.PageResponse;
import com.accenture.franchise.dtos.ProductResponse;
import com.accenture.franchise.errores.DuplicateResourceException;
import com.accenture.franchise.errores.ResourceNotFoundException;
import com.accenture.franchise.modelos.Branch;
import com.accenture.franchise.modelos.Product;
import com.accenture.franchise.servicios.ProductService;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@DisplayName("ProductService")
class ProductServiceTests extends ServiceTestBase {

	private ProductService service;

	@BeforeEach
	void setUp() {
		service = new ProductService(productRepository, branchRepository);
	}

	@Nested
	@DisplayName("addProductToBranch")
	class AddProductToBranch {

		@Test
		@DisplayName("crea el producto con nombre normalizado cuando la sucursal existe y no hay duplicado")
		void addProductToBranchSavesTrimmedProduct() {
			Branch branch = new Branch(10L, 1L, "Centro", Instant.now(), Instant.now());
			Product saved = new Product(100L, 10L, "Hamburguesa", 25, Instant.now(), Instant.now());

			when(branchRepository.findById(10L)).thenReturn(Mono.just(branch));
			when(productRepository.existsInBranch(10L, "Hamburguesa")).thenReturn(Mono.just(false));
			when(productRepository.insert(10L, "Hamburguesa", 25)).thenReturn(Mono.just(saved));

			StepVerifier.create(service.addProductToBranch(10L, "  Hamburguesa  ", 25))
					.expectNext(saved)
					.verifyComplete();

			verify(productRepository).insert(10L, "Hamburguesa", 25);
		}

		@Test
		@DisplayName("lanza ResourceNotFoundException si la sucursal no existe")
		void addProductToBranchThrowsNotFoundWhenBranchMissing() {
			when(branchRepository.findById(99L)).thenReturn(Mono.empty());

			StepVerifier.create(service.addProductToBranch(99L, "Hamburguesa", 10))
					.expectError(ResourceNotFoundException.class)
					.verify();

			verify(productRepository, never()).insert(anyLong(), anyString(), anyInt());
		}

		@Test
		@DisplayName("lanza DuplicateResourceException si el producto ya existe en la sucursal")
		void addProductToBranchThrowsConflictWhenDuplicate() {
			Branch branch = new Branch(10L, 1L, "Centro", Instant.now(), Instant.now());

			when(branchRepository.findById(10L)).thenReturn(Mono.just(branch));
			when(productRepository.existsInBranch(10L, "Hamburguesa")).thenReturn(Mono.just(true));

			StepVerifier.create(service.addProductToBranch(10L, "Hamburguesa", 10))
					.expectError(DuplicateResourceException.class)
					.verify();

			verify(productRepository, never()).insert(anyLong(), anyString(), anyInt());
		}
	}

	@Nested
	@DisplayName("removeProductFromBranch")
	class RemoveProductFromBranch {

		@Test
		@DisplayName("elimina el producto cuando la sucursal y el producto existen")
		void removeProductFromBranchDeletesSuccessfully() {
			Branch branch = new Branch(10L, 1L, "Centro", Instant.now(), Instant.now());

			when(branchRepository.findById(10L)).thenReturn(Mono.just(branch));
			when(productRepository.deleteByIdAndBranchId(100L, 10L)).thenReturn(Mono.just(true));

			StepVerifier.create(service.removeProductFromBranch(10L, 100L))
					.verifyComplete();

			verify(productRepository).deleteByIdAndBranchId(100L, 10L);
		}

		@Test
		@DisplayName("lanza ResourceNotFoundException si la sucursal no existe")
		void removeProductFromBranchThrowsNotFoundWhenBranchMissing() {
			when(branchRepository.findById(99L)).thenReturn(Mono.empty());

			StepVerifier.create(service.removeProductFromBranch(99L, 100L))
					.expectError(ResourceNotFoundException.class)
					.verify();

			verify(productRepository, never()).deleteByIdAndBranchId(anyLong(), anyLong());
		}

		@Test
		@DisplayName("lanza ResourceNotFoundException si el producto no pertenece a la sucursal")
		void removeProductFromBranchThrowsNotFoundWhenProductMissing() {
			Branch branch = new Branch(10L, 1L, "Centro", Instant.now(), Instant.now());

			when(branchRepository.findById(10L)).thenReturn(Mono.just(branch));
			when(productRepository.deleteByIdAndBranchId(999L, 10L)).thenReturn(Mono.just(false));

			StepVerifier.create(service.removeProductFromBranch(10L, 999L))
					.expectError(ResourceNotFoundException.class)
					.verify();
		}
	}

	@Nested
	@DisplayName("updateProductStock")
	class UpdateProductStock {

		@Test
		@DisplayName("actualiza el stock cuando el producto existe")
		void updateProductStockUpdatesSuccessfully() {
			Product existing = new Product(100L, 10L, "Hamburguesa", 25, Instant.now(), Instant.now());
			Product updated = new Product(100L, 10L, "Hamburguesa", 60, Instant.now(), Instant.now());

			when(productRepository.findById(100L)).thenReturn(Mono.just(existing));
			when(productRepository.updateStock(100L, 60)).thenReturn(Mono.just(updated));

			StepVerifier.create(service.updateProductStock(100L, 60))
					.expectNext(updated)
					.verifyComplete();

			verify(productRepository).updateStock(100L, 60);
		}

		@Test
		@DisplayName("lanza ResourceNotFoundException cuando el producto no existe")
		void updateProductStockThrowsNotFoundWhenMissing() {
			when(productRepository.findById(404L)).thenReturn(Mono.empty());

			StepVerifier.create(service.updateProductStock(404L, 60))
					.expectError(ResourceNotFoundException.class)
					.verify();

			verify(productRepository, never()).updateStock(anyLong(), anyInt());
		}
	}

	@Nested
	@DisplayName("updateProductName")
	class UpdateProductName {

		@Test
		@DisplayName("actualiza el nombre normalizado cuando el producto existe y no hay duplicado")
		void updateProductNameUpdatesSuccessfully() {
			Product existing = new Product(100L, 10L, "Hamburguesa", 25, Instant.now(), Instant.now());
			Product updated = new Product(100L, 10L, "Hamburguesa Doble", 25, Instant.now(), Instant.now());

			when(productRepository.findById(100L)).thenReturn(Mono.just(existing));
			when(productRepository.existsInBranchAndIdNot(10L, "Hamburguesa Doble", 100L)).thenReturn(Mono.just(false));
			when(productRepository.updateName(100L, "Hamburguesa Doble")).thenReturn(Mono.just(updated));

			StepVerifier.create(service.updateProductName(100L, "  Hamburguesa Doble  "))
					.expectNext(updated)
					.verifyComplete();

			verify(productRepository).updateName(100L, "Hamburguesa Doble");
		}

		@Test
		@DisplayName("lanza ResourceNotFoundException si el producto no existe")
		void updateProductNameThrowsNotFoundWhenMissing() {
			when(productRepository.findById(404L)).thenReturn(Mono.empty());

			StepVerifier.create(service.updateProductName(404L, "Nuevo Nombre"))
					.expectError(ResourceNotFoundException.class)
					.verify();

			verify(productRepository, never()).updateName(anyLong(), anyString());
		}

		@Test
		@DisplayName("lanza DuplicateResourceException si ya existe otro producto con ese nombre en la sucursal")
		void updateProductNameThrowsConflictWhenDuplicate() {
			Product existing = new Product(100L, 10L, "Hamburguesa", 25, Instant.now(), Instant.now());

			when(productRepository.findById(100L)).thenReturn(Mono.just(existing));
			when(productRepository.existsInBranchAndIdNot(10L, "Papas", 100L)).thenReturn(Mono.just(true));

			StepVerifier.create(service.updateProductName(100L, "Papas"))
					.expectError(DuplicateResourceException.class)
					.verify();

			verify(productRepository, never()).updateName(anyLong(), anyString());
		}
	}

	@Nested
	@DisplayName("listProductsByBranch")
	class ListProductsByBranch {

		@Test
		@DisplayName("retorna la página de productos cuando la sucursal existe")
		void listProductsByBranchReturnsPagedProducts() {
			Branch branch = new Branch(10L, 1L, "Centro", Instant.now(), Instant.now());
			Product item = new Product(100L, 10L, "Hamburguesa", 25, Instant.now(), Instant.now());

			when(branchRepository.findById(10L)).thenReturn(Mono.just(branch));
			when(productRepository.listByBranchId(10L, "Ham", 0, 100)).thenReturn(Flux.just(item));
			when(productRepository.countByBranchId(10L, "Ham")).thenReturn(Mono.just(1L));

			StepVerifier.create(service.listProductsByBranch(10L, "Ham", -5, 500))
					.assertNext(page -> {
						assertEquals(1, page.items().size());
						assertEquals(0, page.offset());
						assertEquals(100, page.limit());
						assertEquals(1L, page.total());
						assertEquals("Hamburguesa", page.items().get(0).name());
					})
					.verifyComplete();
		}

		@Test
		@DisplayName("lanza ResourceNotFoundException si la sucursal no existe")
		void listProductsByBranchThrowsNotFoundWhenBranchMissing() {
			when(branchRepository.findById(99L)).thenReturn(Mono.empty());

			StepVerifier.create(service.listProductsByBranch(99L, null, 0, 20))
					.expectError(ResourceNotFoundException.class)
					.verify();

			verify(productRepository, never()).listByBranchId(anyLong(), anyString(), anyInt(), anyInt());
		}
	}
}
