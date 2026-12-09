package com.accenture.franchise.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.MapPropertySource;
import org.springframework.mock.env.MockEnvironment;

class PostgresUrlEnvironmentPostProcessorTests {

	private final PostgresUrlEnvironmentPostProcessor postProcessor = new PostgresUrlEnvironmentPostProcessor();

	@Test
	void translatesRemotePostgresUrlWithSslMode() {
		MockEnvironment env = new MockEnvironment()
				.withProperty("DB_URL", "postgresql://app_user:secret@db.example.com/franchises");

		postProcessor.postProcessEnvironment(env, new SpringApplication());

		assertThat(env.getProperty("spring.r2dbc.url"))
				.isEqualTo("r2dbc:postgresql://db.example.com:5432/franchises?sslMode=require");
		assertThat(env.getProperty("spring.r2dbc.username")).isEqualTo("app_user");
		assertThat(env.getProperty("spring.r2dbc.password")).isEqualTo("secret");
	}

	@Test
	void translatesLocalhostPostgresUrlWithoutAddingSslMode() {
		MockEnvironment env = new MockEnvironment()
				.withProperty("DB_URL", "postgres://local_user:local_pass@localhost:5433/franchises");

		postProcessor.postProcessEnvironment(env, new SpringApplication());

		assertThat(env.getProperty("spring.r2dbc.url"))
				.isEqualTo("r2dbc:postgresql://localhost:5433/franchises");
		assertThat(env.getProperty("spring.r2dbc.username")).isEqualTo("local_user");
		assertThat(env.getProperty("spring.r2dbc.password")).isEqualTo("local_pass");
	}

	@Test
	void doesNotOverrideExplicitSpringR2dbcUrl() {
		MockEnvironment env = new MockEnvironment();
		env.getPropertySources().addFirst(new MapPropertySource("explicit", Map.of(
				"spring.r2dbc.url", "r2dbc:postgresql://custom-host:5432/custom_db",
				"DB_URL", "postgresql://other:pass@db.example.com/other_db")));

		postProcessor.postProcessEnvironment(env, new SpringApplication());

		assertThat(env.getProperty("spring.r2dbc.url"))
				.isEqualTo("r2dbc:postgresql://custom-host:5432/custom_db");
		assertThat(env.getProperty("spring.r2dbc.username")).isNull();
	}
}
