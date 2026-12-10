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
		franchiseService = new FranchiseService(dbQuerys);
	}

	@Nested
	@DisplayName("createFranchise")
	class CreateFranchise {

		@Test
		@DisplayName("crea la franquicia y normaliza el nombre")
		void createsFranchise() {
			Franchise saved = new Franchise(1L, "McDonald's", null, null);

			when(dbQuerys.franchiseExistsByName("McDonald's")).thenReturn(Mono.just(false));
			when(dbQuerys.insertFranchise("McDonald's")).thenReturn(Mono.just(saved));

			StepVerifier.create(franchiseService.createFranchise("  McDonald's  "))
					.expectNext(saved)
					.verifyComplete();

			verify(dbQuerys).insertFranchise("McDonald's");
		}

		@Test
		@DisplayName("falla si la franquicia ya existe")
		void failsWhenFranchiseAlreadyExists() {
			when(dbQuerys.franchiseExistsByName("McDonald's")).thenReturn(Mono.just(true));

			StepVerifier.create(franchiseService.createFranchise("  McDonald's  "))
					.expectError(DuplicateResourceException.class)
					.verify();

			verify(dbQuerys, never()).insertFranchise(any());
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

			when(dbQuerys.findFranchiseById(1L)).thenReturn(Mono.just(existing));
			when(dbQuerys.franchiseExistsByNameAndIdNot("Burger King", 1L)).thenReturn(Mono.just(false));
			when(dbQuerys.updateFranchiseName(1L, "Burger King")).thenReturn(Mono.just(updated));

			StepVerifier.create(franchiseService.updateFranchiseName(1L, "  Burger King  "))
					.expectNext(updated)
					.verifyComplete();

			verify(dbQuerys).updateFranchiseName(1L, "Burger King");
		}

		@Test
		@DisplayName("no actualiza en BD si el nombre no cambió")
		void returnsExistingWhenNameIsUnchanged() {
			Franchise existing = new Franchise(1L, "McDonald's", null, null);

			when(dbQuerys.findFranchiseById(1L)).thenReturn(Mono.just(existing));
			when(dbQuerys.franchiseExistsByNameAndIdNot("McDonald's", 1L)).thenReturn(Mono.just(false));

			StepVerifier.create(franchiseService.updateFranchiseName(1L, "  McDonald's  "))
					.expectNext(existing)
					.verifyComplete();

			verify(dbQuerys, never()).updateFranchiseName(any(), any());
		}

		@Test
		@DisplayName("falla si la franquicia no existe")
		void failsWhenFranchiseDoesNotExist() {
			when(dbQuerys.findFranchiseById(99L)).thenReturn(Mono.empty());

			StepVerifier.create(franchiseService.updateFranchiseName(99L, "Burger King"))
					.expectError(ResourceNotFoundException.class)
					.verify();

			verify(dbQuerys, never()).franchiseExistsByNameAndIdNot(any(), any());
			verify(dbQuerys, never()).updateFranchiseName(any(), any());
		}

		@Test
		@DisplayName("falla si ya existe otra franquicia con ese nombre")
		void failsWhenDuplicateNameExists() {
			Franchise existing = new Franchise(1L, "McDonald's", null, null);

			when(dbQuerys.findFranchiseById(1L)).thenReturn(Mono.just(existing));
			when(dbQuerys.franchiseExistsByNameAndIdNot("Burger King", 1L)).thenReturn(Mono.just(true));

			StepVerifier.create(franchiseService.updateFranchiseName(1L, "Burger King"))
					.expectError(DuplicateResourceException.class)
					.verify();

			verify(dbQuerys, never()).updateFranchiseName(any(), any());
		}
	}

	@Nested
	@DisplayName("listFranchises")
	class ListFranchises {

		@Test
		@DisplayName("devuelve la página de franquicias")
		void returnsPage() {
			Franchise franchise = new Franchise(1L, "McDonald's", null, null);

			when(dbQuerys.listFranchises(null, null, 0, 20)).thenReturn(Flux.just(franchise));
			when(dbQuerys.countFranchises(null, null)).thenReturn(Mono.just(1L));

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
			when(dbQuerys.listFranchises(1L, "Mc", 0, 100)).thenReturn(Flux.empty());
			when(dbQuerys.countFranchises(1L, "Mc")).thenReturn(Mono.just(0L));

			StepVerifier.create(franchiseService.listFranchises(1L, "Mc", -5, 500))
					.assertNext(page -> {
						assertEquals(0, page.offset());
						assertEquals(100, page.limit());
						assertEquals(0L, page.total());
					})
					.verifyComplete();

			verify(dbQuerys).listFranchises(1L, "Mc", 0, 100);
			verify(dbQuerys).countFranchises(1L, "Mc");
		}
	}

	@Nested
	@DisplayName("getFranchiseDetails")
	class GetFranchiseDetails {

		@Test
		@DisplayName("devuelve el detalle de la franquicia con el conteo de sucursales")
		void returnsFranchiseDetails() {
			Franchise franchise = new Franchise(1L, "McDonald's", null, null);

			when(dbQuerys.findFranchiseById(1L)).thenReturn(Mono.just(franchise));
			when(dbQuerys.countBranchesByFranchiseId(1L, null)).thenReturn(Mono.just(3L));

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
			when(dbQuerys.findFranchiseById(99L)).thenReturn(Mono.empty());

			StepVerifier.create(franchiseService.getFranchiseDetails(99L))
					.expectError(ResourceNotFoundException.class)
					.verify();

			verify(dbQuerys, never()).countBranchesByFranchiseId(any(), any());
		}
	}
}
