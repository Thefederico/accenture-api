package com.accenture.franchise.e2e;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.web.reactive.server.WebTestClient;

import com.accenture.franchise.config.JestStyleExtension;

/**
 * Plantilla base para pruebas E2E con patrón equivalente a Jest:
 * - describe("...", () => {}) -> @Nested + @DisplayName("...")
 * - it("...", () => {})       -> @Test + @DisplayName("...")
 * - beforeEach(...)           -> @BeforeEach
 * - afterEach(...)            -> @AfterEach
 */
@ExtendWith(JestStyleExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class E2ETestTemplate {

	@LocalServerPort
	protected int port;

	@Autowired
	protected DatabaseClient databaseClient;

	protected WebTestClient webTestClient;
	protected final List<Long> createdFranchiseIds = new ArrayList<>();

	@BeforeEach
	void setUpClient() {
		webTestClient = WebTestClient.bindToServer()
				.baseUrl("http://localhost:" + port)
				.build();
	}

	@AfterEach
	void cleanUpFranchises() {
		for (Long id : createdFranchiseIds) {
			databaseClient.sql("DELETE FROM franchises WHERE id = :id")
					.bind("id", id)
					.fetch()
					.rowsUpdated()
					.block();
		}
		createdFranchiseIds.clear();
	}
}
