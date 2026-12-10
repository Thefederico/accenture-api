package com.accenture.franchise.libreria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;

class QueryFilterPipelineTests {

	@Test
	void buildWithoutFiltersReturnsBaseSqlAndNoParams() {
		QueryFilterPipeline.QueryResult result = QueryFilterPipeline
				.from("SELECT id, name FROM franchises")
				.build();

		assertEquals("SELECT id, name FROM franchises", result.sql());
		assertTrue(result.params().isEmpty());
	}

	@Test
	void buildAppliesIdNameOrderOffsetAndLimit() {
		QueryFilterPipeline.QueryResult result = QueryFilterPipeline
				.from("SELECT id, franchise_id, name FROM branches")
				.byId("franchise_id", 7L)
				.byName("  Norte  ")
				.paginate("id ASC", 10, 20)
				.build();

		assertEquals(
				"SELECT id, franchise_id, name FROM branches "
						+ "WHERE franchise_id = :franchise_id AND LOWER(name) LIKE LOWER(:name) "
						+ "ORDER BY id ASC OFFSET :offset LIMIT :limit",
				result.sql());
		assertEquals(7L, result.params().get("franchise_id"));
		assertEquals("%Norte%", result.params().get("name"));
		assertEquals(10, result.params().get("offset"));
		assertEquals(20, result.params().get("limit"));
	}

	@Test
	void buildSkipsNullOrBlankFiltersAndClampsPagination() {
		QueryFilterPipeline.QueryResult result = QueryFilterPipeline
				.from("SELECT id, name FROM franchises")
				.byId("id", null)
				.byName("   ")
				.paginate(null, -5, 500)
				.build();

		assertEquals("SELECT id, name FROM franchises OFFSET :offset LIMIT :limit", result.sql());
		assertEquals(2, result.params().size());
		assertEquals(0, result.params().get("offset"));
		assertEquals(100, result.params().get("limit"));
	}

	@Test
	void buildAppendsAndWhenBaseSqlAlreadyHasWhere() {
		QueryFilterPipeline.QueryResult result = QueryFilterPipeline
				.from("SELECT id, name FROM branches WHERE franchise_id = :fid")
				.byName("Centro")
				.build();

		assertEquals(
				"SELECT id, name FROM branches WHERE franchise_id = :fid AND LOWER(name) LIKE LOWER(:name)",
				result.sql());
		assertEquals("%Centro%", result.params().get("name"));
	}

	@Test
	void rejectsUnsafeColumnIdentifiers() {
		assertThrows(IllegalArgumentException.class, () ->
				QueryFilterPipeline.from("SELECT * FROM franchises").byId("id; DROP TABLE franchises", 1L));
	}

	@Test
	void bindToBindsEveryParameterOnDatabaseClient() {
		DatabaseClient client = mock(DatabaseClient.class);
		DatabaseClient.GenericExecuteSpec spec = mock(DatabaseClient.GenericExecuteSpec.class);

		QueryFilterPipeline.QueryResult result = QueryFilterPipeline
				.from("SELECT id, name FROM franchises")
				.byId("id", 3L)
				.paginate(null, 0, 10)
				.build();

		when(client.sql(result.sql())).thenReturn(spec);
		when(spec.bind("id", 3L)).thenReturn(spec);
		when(spec.bind("offset", 0)).thenReturn(spec);
		when(spec.bind("limit", 10)).thenReturn(spec);

		result.bindTo(client);

		verify(client).sql(result.sql());
		verify(spec).bind("id", 3L);
		verify(spec).bind("offset", 0);
		verify(spec).bind("limit", 10);
	}
}
