package com.accenture.franchise.repositorios;

import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.r2dbc.core.DatabaseClient;

import com.accenture.franchise.config.JestStyleExtension;

/**
 * Plantilla base para pruebas de repositorios con patrón equivalente a Jest:
 * - describe("...", () => {}) -> @Nested + @DisplayName("...")
 * - it("...", () => {})       -> @Test + @DisplayName("...")
 * - beforeEach(...)           -> @BeforeEach
 * - afterEach(...)            -> @AfterEach
 */
@ExtendWith(JestStyleExtension.class)
public abstract class RepositoryTestTemplate {

	protected DatabaseClient client;
	protected DatabaseClient.GenericExecuteSpec spec;
	protected DbQuerys dbQuerys;

	@BeforeEach
	void setUpRepositoryMocks() {
		client = mock(DatabaseClient.class);
		spec = mock(DatabaseClient.GenericExecuteSpec.class);
		dbQuerys = new DbQuerys(client);
	}
}
