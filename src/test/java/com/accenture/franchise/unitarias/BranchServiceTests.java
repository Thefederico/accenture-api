package com.accenture.franchise.unitarias;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.accenture.franchise.dtos.BranchDetailResponse;
import com.accenture.franchise.dtos.BranchResponse;
import com.accenture.franchise.dtos.FranchiseResponse;
import com.accenture.franchise.errores.DuplicateResourceException;
import com.accenture.franchise.errores.ResourceNotFoundException;
import com.accenture.franchise.modelos.Branch;
import com.accenture.franchise.modelos.Franchise;
import com.accenture.franchise.servicios.BranchService;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@DisplayName("BranchService")
class BranchServiceTests extends ServiceTestBase {

	private BranchService branchService;

	@BeforeEach
	void setUp() {
		branchService = new BranchService(branchRepository, franchiseRepository);
	}

	@Nested
	@DisplayName("addBranchToFranchise")
	class AddBranchToFranchise {

		@Test
		@DisplayName("crea la sucursal y normaliza el nombre")
		void createsBranch() {
			Franchise franchise = new Franchise(1L, "McDonald's", null, null);
			Branch saved = new Branch(10L, 1L, "Centro", null, null);

			when(franchiseRepository.findById(1L)).thenReturn(Mono.just(franchise));
			when(branchRepository.existsInFranchise(1L, "Centro")).thenReturn(Mono.just(false));
			when(branchRepository.insert(1L, "Centro")).thenReturn(Mono.just(saved));

			StepVerifier.create(branchService.addBranchToFranchise(1L, "  Centro  "))
					.expectNext(saved)
					.verifyComplete();

			verify(branchRepository).insert(1L, "Centro");
		}

		@Test
		@DisplayName("falla si la franquicia no existe")
		void failsWhenFranchiseDoesNotExist() {
			when(franchiseRepository.findById(99L)).thenReturn(Mono.empty());

			StepVerifier.create(branchService.addBranchToFranchise(99L, "Centro"))
					.expectError(ResourceNotFoundException.class)
					.verify();

			verify(branchRepository, never()).insert(any(), any());
		}

		@Test
		@DisplayName("falla si la sucursal ya existe")
		void failsWhenBranchAlreadyExists() {
			Franchise franchise = new Franchise(1L, "McDonald's", null, null);

			when(franchiseRepository.findById(1L)).thenReturn(Mono.just(franchise));
			when(branchRepository.existsInFranchise(1L, "Centro")).thenReturn(Mono.just(true));

			StepVerifier.create(branchService.addBranchToFranchise(1L, "Centro"))
					.expectError(DuplicateResourceException.class)
					.verify();

			verify(branchRepository, never()).insert(any(), any());
		}
	}

	@Nested
	@DisplayName("listBranchesByFranchise")
	class ListBranchesByFranchise {

		@Test
		@DisplayName("devuelve la página de sucursales")
		void returnsPage() {
			Franchise franchise = new Franchise(1L, "McDonald's", null, null);
			Branch branch = new Branch(10L, 1L, "Centro", null, null);

			when(franchiseRepository.findById(1L)).thenReturn(Mono.just(franchise));
			when(branchRepository.listByFranchiseId(1L, null, 0, 20)).thenReturn(Flux.just(branch));
			when(branchRepository.countByFranchiseId(1L, null)).thenReturn(Mono.just(1L));

			StepVerifier.create(branchService.listBranchesByFranchise(1L, null, 0, 20))
					.assertNext(page -> {
						BranchResponse item = page.items().get(0);
						assertEquals("Centro", item.name());
						assertEquals(1L, page.total());
					})
					.verifyComplete();
		}

		@Test
		@DisplayName("falla si la franquicia no existe")
		void failsWhenFranchiseDoesNotExist() {
			when(franchiseRepository.findById(99L)).thenReturn(Mono.empty());

			StepVerifier.create(branchService.listBranchesByFranchise(99L, null, 0, 20))
					.expectError(ResourceNotFoundException.class)
					.verify();

			verify(branchRepository, never()).listByFranchiseId(any(), any(), anyInt(), anyInt());
		}
	}

	@Nested
	@DisplayName("getBranchById")
	class GetBranchById {

		@Test
		@DisplayName("devuelve detalle sin franquicia cuando includeFranchise es false")
		void returnsBranchWithoutFranchise() {
			Branch branch = new Branch(10L, 1L, "Centro", null, null);
			when(branchRepository.findById(10L)).thenReturn(Mono.just(branch));

			StepVerifier.create(branchService.getBranchById(10L, false))
					.assertNext(detail -> {
						assertEquals(10L, detail.id());
						assertEquals("Centro", detail.name());
						assertEquals(null, detail.franchise());
					})
					.verifyComplete();

			verify(branchRepository, never()).findDetailById(any());
		}

		@Test
		@DisplayName("devuelve detalle con franquicia cuando includeFranchise es true")
		void returnsBranchWithFranchise() {
			FranchiseResponse franchise = new FranchiseResponse(1L, "McDonald's", null, null);
			BranchDetailResponse detail = new BranchDetailResponse(10L, 1L, "Centro", null, null, franchise);
			when(branchRepository.findDetailById(10L)).thenReturn(Mono.just(detail));

			StepVerifier.create(branchService.getBranchById(10L, true))
					.assertNext(result -> {
						assertEquals(10L, result.id());
						assertEquals("McDonald's", result.franchise().name());
					})
					.verifyComplete();

			verify(branchRepository, never()).findById(any());
		}

		@Test
		@DisplayName("falla si la sucursal no existe")
		void failsWhenBranchDoesNotExist() {
			when(branchRepository.findById(99L)).thenReturn(Mono.empty());

			StepVerifier.create(branchService.getBranchById(99L, false))
					.expectError(ResourceNotFoundException.class)
					.verify();
		}
	}

	@Nested
	@DisplayName("updateBranchName")
	class UpdateBranchName {

		@Test
		@DisplayName("actualiza el nombre y normaliza espacios")
		void updatesName() {
			Branch existing = new Branch(10L, 1L, "Centro", null, null);
			Branch updated = new Branch(10L, 1L, "Norte", null, null);

			when(branchRepository.findById(10L)).thenReturn(Mono.just(existing));
			when(branchRepository.existsInFranchiseAndIdNot(1L, "Norte", 10L)).thenReturn(Mono.just(false));
			when(branchRepository.updateName(10L, "Norte")).thenReturn(Mono.just(updated));

			StepVerifier.create(branchService.updateBranchName(10L, "  Norte  "))
					.expectNext(updated)
					.verifyComplete();

			verify(branchRepository).updateName(10L, "Norte");
		}

		@Test
		@DisplayName("no actualiza en BD si el nombre no cambió")
		void returnsExistingWhenNameIsUnchanged() {
			Branch existing = new Branch(10L, 1L, "Centro", null, null);

			when(branchRepository.findById(10L)).thenReturn(Mono.just(existing));
			when(branchRepository.existsInFranchiseAndIdNot(1L, "Centro", 10L)).thenReturn(Mono.just(false));

			StepVerifier.create(branchService.updateBranchName(10L, "  Centro  "))
					.expectNext(existing)
					.verifyComplete();

			verify(branchRepository, never()).updateName(any(), any());
		}

		@Test
		@DisplayName("falla si la sucursal no existe")
		void failsWhenBranchDoesNotExist() {
			when(branchRepository.findById(99L)).thenReturn(Mono.empty());

			StepVerifier.create(branchService.updateBranchName(99L, "Norte"))
					.expectError(ResourceNotFoundException.class)
					.verify();

			verify(branchRepository, never()).updateName(any(), any());
		}

		@Test
		@DisplayName("falla si ya existe otra sucursal con ese nombre")
		void failsWhenDuplicateNameExists() {
			Branch existing = new Branch(10L, 1L, "Centro", null, null);

			when(branchRepository.findById(10L)).thenReturn(Mono.just(existing));
			when(branchRepository.existsInFranchiseAndIdNot(1L, "Norte", 10L)).thenReturn(Mono.just(true));

			StepVerifier.create(branchService.updateBranchName(10L, "Norte"))
					.expectError(DuplicateResourceException.class)
					.verify();

			verify(branchRepository, never()).updateName(any(), any());
		}
	}
}
