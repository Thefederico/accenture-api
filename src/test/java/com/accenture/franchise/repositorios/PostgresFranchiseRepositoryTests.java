package com.accenture.franchise.repositorios;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.function.BiFunction;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.RowsFetchSpec;

import com.accenture.franchise.modelos.Franchise;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@DisplayName("PostgresFranchiseRepository")
class PostgresFranchiseRepositoryTests extends RepositoryTestTemplate {

	@Nested
	@DisplayName("findById")
	class FindById {

		@Test
		@DisplayName("devuelve vacío cuando el id es null")
		void findByIdReturnsEmptyWhenIdIsNull() {
			StepVerifier.create(franchiseRepository.findById(null))
					.verifyComplete();

			verifyNoInteractions(client);
		}

		@Test
		@DisplayName("usa QueryFilterPipeline cuando el id no es null")
		@SuppressWarnings("unchecked")
		void findByIdUsesQueryFilterPipeline() {
			RowsFetchSpec<Franchise> fetchSpec = mock(RowsFetchSpec.class);
			String expectedSql = "SELECT id, name, created_at, updated_at FROM franchises WHERE id = :id";

			when(client.sql(expectedSql)).thenReturn(spec);
			when(spec.bind("id", 5L)).thenReturn(spec);
			when(spec.map(any(BiFunction.class))).thenReturn(fetchSpec);
			when(fetchSpec.one()).thenReturn(Mono.empty());

			StepVerifier.create(franchiseRepository.findById(5L))
					.verifyComplete();

			verify(client).sql(expectedSql);
			verify(spec).bind("id", 5L);
		}
	}

	@Nested
	@DisplayName("list y count")
	class ListAndCount {

		@Test
		@DisplayName("aplica filtros de id, nombre y paginación")
		@SuppressWarnings("unchecked")
		void listAppliesIdNameAndPaginationFilters() {
			RowsFetchSpec<Franchise> fetchSpec = mock(RowsFetchSpec.class);
			String expectedSql = "SELECT id, name, created_at, updated_at FROM franchises "
					+ "WHERE id = :id AND LOWER(name) LIKE LOWER(:name) "
					+ "ORDER BY id OFFSET :offset LIMIT :limit";

			when(client.sql(expectedSql)).thenReturn(spec);
			when(spec.bind("id", 10L)).thenReturn(spec);
			when(spec.bind("name", "%Burger%")).thenReturn(spec);
			when(spec.bind("offset", 0)).thenReturn(spec);
			when(spec.bind("limit", 20)).thenReturn(spec);
			when(spec.map(any(BiFunction.class))).thenReturn(fetchSpec);
			when(fetchSpec.all()).thenReturn(Flux.empty());

			StepVerifier.create(franchiseRepository.list(10L, "  Burger  ", 0, 20))
					.verifyComplete();

			verify(client).sql(expectedSql);
			verify(spec).bind("id", 10L);
			verify(spec).bind("name", "%Burger%");
			verify(spec).bind("offset", 0);
			verify(spec).bind("limit", 20);
		}

		@Test
		@DisplayName("solo pagina cuando los filtros opcionales son nulos o vacíos")
		@SuppressWarnings("unchecked")
		void listWithoutOptionalFiltersOnlyPaginates() {
			RowsFetchSpec<Franchise> fetchSpec = mock(RowsFetchSpec.class);
			String expectedSql = "SELECT id, name, created_at, updated_at FROM franchises "
					+ "ORDER BY id OFFSET :offset LIMIT :limit";

			when(client.sql(expectedSql)).thenReturn(spec);
			when(spec.bind("offset", 5)).thenReturn(spec);
			when(spec.bind("limit", 15)).thenReturn(spec);
			when(spec.map(any(BiFunction.class))).thenReturn(fetchSpec);
			when(fetchSpec.all()).thenReturn(Flux.empty());

			StepVerifier.create(franchiseRepository.list(null, "   ", 5, 15))
					.verifyComplete();

			verify(client).sql(expectedSql);
			verify(spec).bind("offset", 5);
			verify(spec).bind("limit", 15);
		}

		@Test
		@DisplayName("aplica filtros de id y nombre en count")
		@SuppressWarnings("unchecked")
		void countAppliesIdAndNameFilters() {
			RowsFetchSpec<Long> fetchSpec = mock(RowsFetchSpec.class);
			String expectedSql = "SELECT COUNT(1) AS total FROM franchises "
					+ "WHERE id = :id AND LOWER(name) LIKE LOWER(:name)";

			when(client.sql(expectedSql)).thenReturn(spec);
			when(spec.bind("id", 3L)).thenReturn(spec);
			when(spec.bind("name", "%Cafe%")).thenReturn(spec);
			when(spec.map(any(BiFunction.class))).thenReturn(fetchSpec);
			when(fetchSpec.one()).thenReturn(Mono.just(1L));

			StepVerifier.create(franchiseRepository.count(3L, "Cafe"))
					.expectNext(1L)
					.verifyComplete();

			verify(client).sql(expectedSql);
			verify(spec).bind("id", 3L);
			verify(spec).bind("name", "%Cafe%");
		}
	}
}
