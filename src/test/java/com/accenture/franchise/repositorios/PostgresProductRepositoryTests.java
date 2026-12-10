package com.accenture.franchise.repositorios;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.function.BiFunction;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.FetchSpec;
import org.springframework.r2dbc.core.RowsFetchSpec;

import com.accenture.franchise.modelos.Product;

import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@DisplayName("PostgresProductRepository")
class PostgresProductRepositoryTests extends RepositoryTestTemplate {

	@Nested
	@DisplayName("findById")
	class FindById {

		@Test
		@DisplayName("devuelve vacío cuando el id es null")
		void findByIdReturnsEmptyWhenIdIsNull() {
			StepVerifier.create(productRepository.findById(null))
					.verifyComplete();

			verifyNoInteractions(client);
		}

		@Test
		@DisplayName("consulta el producto por id cuando es válido")
		@SuppressWarnings("unchecked")
		void findByIdQueriesByIdWhenValid() {
			RowsFetchSpec<Product> fetchSpec = mock(RowsFetchSpec.class);
			Product expected = new Product(1L, 10L, "Hamburguesa", 15, Instant.now(), Instant.now());

			when(client.sql(anyString())).thenReturn(spec);
			when(spec.bind("id", 1L)).thenReturn(spec);
			when(spec.map(any(BiFunction.class))).thenReturn(fetchSpec);
			when(fetchSpec.one()).thenReturn(Mono.just(expected));

			StepVerifier.create(productRepository.findById(1L))
					.expectNext(expected)
					.verifyComplete();

			verify(spec).bind("id", 1L);
		}
	}

	@Nested
	@DisplayName("insert")
	class Insert {

		@Test
		@DisplayName("inserta el producto haciendo bind de branchId, name y stock")
		@SuppressWarnings("unchecked")
		void insertBindsFieldsAndReturnsCreatedProduct() {
			RowsFetchSpec<Product> fetchSpec = mock(RowsFetchSpec.class);
			Product created = new Product(2L, 10L, "Papas", 30, Instant.now(), Instant.now());

			when(client.sql(anyString())).thenReturn(spec);
			when(spec.bind("branchId", 10L)).thenReturn(spec);
			when(spec.bind("name", "Papas")).thenReturn(spec);
			when(spec.bind("stock", 30)).thenReturn(spec);
			when(spec.map(any(BiFunction.class))).thenReturn(fetchSpec);
			when(fetchSpec.one()).thenReturn(Mono.just(created));

			StepVerifier.create(productRepository.insert(10L, "Papas", 30))
					.expectNext(created)
					.verifyComplete();

			verify(spec).bind("branchId", 10L);
			verify(spec).bind("name", "Papas");
			verify(spec).bind("stock", 30);
		}
	}

	@Nested
	@DisplayName("deleteByIdAndBranchId")
	class DeleteByIdAndBranchId {

		@Test
		@DisplayName("devuelve true cuando elimina al menos una fila")
		@SuppressWarnings("unchecked")
		void deleteReturnsTrueWhenRowDeleted() {
			FetchSpec<java.util.Map<String, Object>> fetchSpec = mock(FetchSpec.class);

			when(client.sql(anyString())).thenReturn(spec);
			when(spec.bind("id", 3L)).thenReturn(spec);
			when(spec.bind("branchId", 10L)).thenReturn(spec);
			when(spec.fetch()).thenReturn(fetchSpec);
			when(fetchSpec.rowsUpdated()).thenReturn(Mono.just(1L));

			StepVerifier.create(productRepository.deleteByIdAndBranchId(3L, 10L))
					.expectNext(true)
					.verifyComplete();

			verify(spec).bind("id", 3L);
			verify(spec).bind("branchId", 10L);
		}

		@Test
		@DisplayName("devuelve false cuando no encuentra el producto en la sucursal")
		@SuppressWarnings("unchecked")
		void deleteReturnsFalseWhenNoRowDeleted() {
			FetchSpec<java.util.Map<String, Object>> fetchSpec = mock(FetchSpec.class);

			when(client.sql(anyString())).thenReturn(spec);
			when(spec.bind("id", 99L)).thenReturn(spec);
			when(spec.bind("branchId", 10L)).thenReturn(spec);
			when(spec.fetch()).thenReturn(fetchSpec);
			when(fetchSpec.rowsUpdated()).thenReturn(Mono.just(0L));

			StepVerifier.create(productRepository.deleteByIdAndBranchId(99L, 10L))
					.expectNext(false)
					.verifyComplete();
		}
	}

	@Nested
	@DisplayName("updateStock")
	class UpdateStock {

		@Test
		@DisplayName("actualiza el stock haciendo bind de id y stock")
		@SuppressWarnings("unchecked")
		void updateStockBindsIdAndStock() {
			RowsFetchSpec<Product> fetchSpec = mock(RowsFetchSpec.class);
			Product updated = new Product(4L, 10L, "Malteada", 50, Instant.now(), Instant.now());

			when(client.sql(anyString())).thenReturn(spec);
			when(spec.bind("id", 4L)).thenReturn(spec);
			when(spec.bind("stock", 50)).thenReturn(spec);
			when(spec.map(any(BiFunction.class))).thenReturn(fetchSpec);
			when(fetchSpec.one()).thenReturn(Mono.just(updated));

			StepVerifier.create(productRepository.updateStock(4L, 50))
					.expectNext(updated)
					.verifyComplete();

			verify(spec).bind("id", 4L);
			verify(spec).bind("stock", 50);
		}
	}
}
