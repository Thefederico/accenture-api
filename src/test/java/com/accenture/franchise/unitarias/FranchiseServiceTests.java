package com.accenture.franchise.unitarias;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.accenture.franchise.dtos.BranchTopProductResponse;
import com.accenture.franchise.dtos.FranchiseResponse;
import com.accenture.franchise.errores.DuplicateResourceException;
import com.accenture.franchise.errores.ResourceNotFoundException;
import com.accenture.franchise.modelos.Franchise;
import com.accenture.franchise.servicios.FranchiseService;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@DisplayName("FranchiseService")
class FranchiseServiceTests extends ServiceTestBase {

	private FranchiseService franchiseService;

	@BeforeEach
	void setUp() {
		franchiseService = new FranchiseService(franchiseRepository, branchRepository, productRepository);
	}

	@Nested
	@DisplayName("createFranchise")
	class CreateFranchise {

		@Test
		@DisplayName("crea la franquicia y normaliza el nombre")
		void createsFranchise() {
			Franchise saved = new Franchise(1L, "McDonald's", null, null);

			when(franchiseRepository.existsByName("McDonald's")).thenReturn(Mono.just(false));
			when(franchiseRepository.insert("McDonald's")).thenReturn(Mono.just(saved));

			StepVerifier.create(franchiseService.createFranchise("  McDonald's  "))
					.expectNext(saved)
					.verifyComplete();

			verify(franchiseRepository).insert("McDonald's");
		}

		@Test
		@DisplayName("falla si la franquicia ya existe")
		void failsWhenFranchiseAlreadyExists() {
			when(franchiseRepository.existsByName("McDonald's")).thenReturn(Mono.just(true));

			StepVerifier.create(franchiseService.createFranchise("  McDonald's  "))
					.expectError(DuplicateResourceException.class)
					.verify();

			verify(franchiseRepository, never()).insert(any());
		}
	}

	@Nested
	@DisplayName("updateFranchiseName")
	class UpdateFranchiseName {

		@Test
		@DisplayName("actualiza el nombre y normaliza espacios")
		void updatesName() {
			Franchise existing = new Franchise(1L, "McDonald's", null, null);
			Franchise updated = new Franchise(1L, "Burger King", null, null);

			when(franchiseRepository.findById(1L)).thenReturn(Mono.just(existing));
			when(franchiseRepository.existsByNameAndIdNot("Burger King", 1L)).thenReturn(Mono.just(false));
			when(franchiseRepository.updateName(1L, "Burger King")).thenReturn(Mono.just(updated));

			StepVerifier.create(franchiseService.updateFranchiseName(1L, "  Burger King  "))
					.expectNext(updated)
					.verifyComplete();

			verify(franchiseRepository).updateName(1L, "Burger King");
		}

		@Test
		@DisplayName("no actualiza en BD si el nombre no cambió")
		void returnsExistingWhenNameIsUnchanged() {
			Franchise existing = new Franchise(1L, "McDonald's", null, null);

			when(franchiseRepository.findById(1L)).thenReturn(Mono.just(existing));
			when(franchiseRepository.existsByNameAndIdNot("McDonald's", 1L)).thenReturn(Mono.just(false));

			StepVerifier.create(franchiseService.updateFranchiseName(1L, "  McDonald's  "))
					.expectNext(existing)
					.verifyComplete();

			verify(franchiseRepository, never()).updateName(any(), any());
		}

		@Test
		@DisplayName("falla si la franquicia no existe")
		void failsWhenFranchiseDoesNotExist() {
			when(franchiseRepository.findById(99L)).thenReturn(Mono.empty());

			StepVerifier.create(franchiseService.updateFranchiseName(99L, "Burger King"))
					.expectError(ResourceNotFoundException.class)
					.verify();

			verify(franchiseRepository, never()).existsByNameAndIdNot(any(), any());
			verify(franchiseRepository, never()).updateName(any(), any());
		}

		@Test
		@DisplayName("falla si ya existe otra franquicia con ese nombre")
		void failsWhenDuplicateNameExists() {
			Franchise existing = new Franchise(1L, "McDonald's", null, null);

			when(franchiseRepository.findById(1L)).thenReturn(Mono.just(existing));
			when(franchiseRepository.existsByNameAndIdNot("Burger King", 1L)).thenReturn(Mono.just(true));

			StepVerifier.create(franchiseService.updateFranchiseName(1L, "Burger King"))
					.expectError(DuplicateResourceException.class)
					.verify();

			verify(franchiseRepository, never()).updateName(any(), any());
		}
	}

	@Nested
	@DisplayName("listFranchises")
	class ListFranchises {

		@Test
		@DisplayName("devuelve la página de franquicias")
		void returnsPage() {
			Franchise franchise = new Franchise(1L, "McDonald's", null, null);

			when(franchiseRepository.list(null, null, 0, 20)).thenReturn(Flux.just(franchise));
			when(franchiseRepository.count(null, null)).thenReturn(Mono.just(1L));

			StepVerifier.create(franchiseService.listFranchises(null, null, 0, 20))
					.assertNext(page -> {
						FranchiseResponse item = page.items().get(0);
						assertEquals(1L, item.id());
						assertEquals("McDonald's", item.name());
						assertEquals(0, page.offset());
						assertEquals(20, page.limit());
						assertEquals(1L, page.total());
					})
					.verifyComplete();
		}

		@Test
		@DisplayName("ajusta offset y limit fuera de rango")
		void clampsOffsetAndLimit() {
			when(franchiseRepository.list(1L, "Mc", 0, 100)).thenReturn(Flux.empty());
			when(franchiseRepository.count(1L, "Mc")).thenReturn(Mono.just(0L));

			StepVerifier.create(franchiseService.listFranchises(1L, "Mc", -5, 500))
					.assertNext(page -> {
						assertEquals(0, page.offset());
						assertEquals(100, page.limit());
						assertEquals(0L, page.total());
					})
					.verifyComplete();

			verify(franchiseRepository).list(1L, "Mc", 0, 100);
			verify(franchiseRepository).count(1L, "Mc");
		}
	}

	@Nested
	@DisplayName("getFranchiseDetails")
	class GetFranchiseDetails {

		@Test
		@DisplayName("devuelve el detalle de la franquicia con el conteo de sucursales")
		void returnsFranchiseDetails() {
			Franchise franchise = new Franchise(1L, "McDonald's", null, null);

			when(franchiseRepository.findById(1L)).thenReturn(Mono.just(franchise));
			when(branchRepository.countByFranchiseId(1L, null)).thenReturn(Mono.just(3L));

			StepVerifier.create(franchiseService.getFranchiseDetails(1L))
					.assertNext(detail -> {
						assertEquals(1L, detail.id());
						assertEquals("McDonald's", detail.name());
						assertEquals(3L, detail.branchCount());
					})
					.verifyComplete();
		}

		@Test
		@DisplayName("falla si la franquicia no existe")
		void failsWhenFranchiseDoesNotExist() {
			when(franchiseRepository.findById(99L)).thenReturn(Mono.empty());

			StepVerifier.create(franchiseService.getFranchiseDetails(99L))
					.expectError(ResourceNotFoundException.class)
					.verify();

			verify(branchRepository, never()).countByFranchiseId(any(), any());
		}
	}

	@Nested
	@DisplayName("getTopStockProductsByFranchise")
	class GetTopStockProductsByFranchise {

		@Test
		@DisplayName("retorna el producto con mayor stock por sucursal cuando la franquicia existe")
		void returnsTopStockProductsByBranch() {
			Franchise franchise = new Franchise(1L, "McDonald's", null, null);
			BranchTopProductResponse top = new BranchTopProductResponse(10L, "Centro", 5L, "Big Mac", 90);

			when(franchiseRepository.findById(1L)).thenReturn(Mono.just(franchise));
			when(productRepository.findTopStockProductsByFranchiseId(1L)).thenReturn(Flux.just(top));

			StepVerifier.create(franchiseService.getTopStockProductsByFranchise(1L))
					.expectNext(top)
					.verifyComplete();

			verify(productRepository).findTopStockProductsByFranchiseId(1L);
		}

		@Test
		@DisplayName("falla con ResourceNotFoundException si la franquicia no existe")
		void failsWhenFranchiseDoesNotExist() {
			when(franchiseRepository.findById(99L)).thenReturn(Mono.empty());

			StepVerifier.create(franchiseService.getTopStockProductsByFranchise(99L))
					.expectError(ResourceNotFoundException.class)
					.verify();

			verify(productRepository, never()).findTopStockProductsByFranchiseId(any());
		}
	}
}
