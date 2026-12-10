package com.accenture.franchise.repositorios.r2dbc;

import java.time.Instant;
import java.time.OffsetDateTime;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import com.accenture.franchise.libreria.QueryFilterPipeline;
import com.accenture.franchise.modelos.Franchise;
import com.accenture.franchise.repositorios.FranchiseRepository;

import io.r2dbc.spi.Row;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public class PostgresFranchiseRepository implements FranchiseRepository {

	private final DatabaseClient client;

	public PostgresFranchiseRepository(DatabaseClient client) {
		this.client = client;
	}

	@Override
	public Mono<Boolean> existsByName(String name) {
		return client.sql("SELECT COUNT(1) AS total FROM franchises WHERE LOWER(name) = LOWER(:name)")
				.bind("name", name)
				.map((row, meta) -> row.get("total", Long.class) > 0)
				.one()
				.defaultIfEmpty(false);
	}

	@Override
	public Mono<Boolean> existsByNameAndIdNot(String name, Long id) {
		return client.sql("SELECT COUNT(1) AS total FROM franchises WHERE LOWER(name) = LOWER(:name) AND id <> :id")
				.bind("name", name)
				.bind("id", id)
				.map((row, meta) -> row.get("total", Long.class) > 0)
				.one()
				.defaultIfEmpty(false);
	}

	@Override
	public Mono<Franchise> findById(Long id) {
		if (id == null) {
			return Mono.empty();
		}
		return QueryFilterPipeline.from("SELECT id, name, created_at, updated_at FROM franchises")
				.byId("id", id)
				.build()
				.bindTo(client)
				.map((row, meta) -> mapFranchise(row))
				.one();
	}

	@Override
	public Mono<Franchise> insert(String name) {
		return client.sql("""
				INSERT INTO franchises (name)
				VALUES (:name)
				RETURNING id, name, created_at, updated_at
				""")
				.bind("name", name)
				.map((row, meta) -> mapFranchise(row))
				.one();
	}

	@Override
	public Mono<Franchise> updateName(Long id, String name) {
		return client.sql("""
				UPDATE franchises
				SET name = :name, updated_at = NOW()
				WHERE id = :id
				RETURNING id, name, created_at, updated_at
				""")
				.bind("id", id)
				.bind("name", name)
				.map((row, meta) -> mapFranchise(row))
				.one();
	}

	@Override
	public Flux<Franchise> list(Long id, String name, int offset, int limit) {
		return QueryFilterPipeline.from("SELECT id, name, created_at, updated_at FROM franchises")
				.byId("id", id)
				.byName(name)
				.paginate("id", offset, limit)
				.build()
				.bindTo(client)
				.map((row, meta) -> mapFranchise(row))
				.all();
	}

	@Override
	public Mono<Long> count(Long id, String name) {
		return QueryFilterPipeline.from("SELECT COUNT(1) AS total FROM franchises")
				.byId("id", id)
				.byName(name)
				.build()
				.bindTo(client)
				.map((row, meta) -> row.get("total", Long.class))
				.one()
				.defaultIfEmpty(0L);
	}

	private Franchise mapFranchise(Row row) {
		return new Franchise(
				row.get("id", Long.class),
				row.get("name", String.class),
				toInstant(row, "created_at"),
				toInstant(row, "updated_at")
		);
	}

	private Instant toInstant(Row row, String column) {
		OffsetDateTime value = row.get(column, OffsetDateTime.class);
		return value != null ? value.toInstant() : null;
	}
}
