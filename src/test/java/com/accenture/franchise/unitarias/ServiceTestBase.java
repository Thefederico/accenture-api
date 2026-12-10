package com.accenture.franchise.unitarias;

import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;

import com.accenture.franchise.config.JestStyleExtension;
import com.accenture.franchise.repositorios.DbQuerys;

/**
 * Base para pruebas unitarias de servicios con patrón equivalente a Jest:
 * - describe("...", () => {}) -> @Nested + @DisplayName("...")
 * - it("...", () => {})       -> @Test + @DisplayName("...")
 * - beforeEach(...)           -> @BeforeEach
 * - afterEach(...)            -> @AfterEach
 */
@ExtendWith(JestStyleExtension.class)
abstract class ServiceTestBase {

	protected DbQuerys dbQuerys;

	@BeforeEach
	void setUpMocks() {
		dbQuerys = mock(DbQuerys.class);
	}
}
