package com.accenture.franchise.unitarias;

import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;

import com.accenture.franchise.config.JestStyleExtension;
import com.accenture.franchise.repositorios.BranchRepository;
import com.accenture.franchise.repositorios.FranchiseRepository;
import com.accenture.franchise.repositorios.ProductRepository;

/**
 * Base para pruebas unitarias de servicios con patrón equivalente a Jest:
 * - describe("...", () => {}) -> @Nested + @DisplayName("...")
 * - it("...", () => {})       -> @Test + @DisplayName("...")
 * - beforeEach(...)           -> @BeforeEach
 * - afterEach(...)            -> @AfterEach
 */
@ExtendWith(JestStyleExtension.class)
abstract class ServiceTestBase {

	protected FranchiseRepository franchiseRepository;
	protected BranchRepository branchRepository;
	protected ProductRepository productRepository;

	@BeforeEach
	void setUpMocks() {
		franchiseRepository = mock(FranchiseRepository.class);
		branchRepository = mock(BranchRepository.class);
		productRepository = mock(ProductRepository.class);
	}
}
