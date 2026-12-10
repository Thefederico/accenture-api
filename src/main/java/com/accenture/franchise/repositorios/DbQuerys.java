package com.accenture.franchise.repositorios;

import java.time.Instant;
import java.time.OffsetDateTime;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import com.accenture.franchise.modelos.Franchise;

import io.r2dbc.spi.Row;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

// TODO: separar en repositorios por entidad 
@Repository
public class DbQuerys {

    private final DatabaseClient client;

    public DbQuerys(DatabaseClient client) {
        this.client = client;
    }

    public Mono<Boolean> franchiseExistsByName(String name) {
        return client.sql("SELECT COUNT(1) AS total FROM franchises WHERE LOWER(name) = LOWER(:name)")
                .bind("name", name)
                .map((row, meta) -> row.get("total", Long.class) > 0)
                .one()
                .defaultIfEmpty(false);
    }

    public Mono<Boolean> franchiseExistsByNameAndIdNot(String name, Long id) {
        return client.sql("SELECT COUNT(1) AS total FROM franchises WHERE LOWER(name) = LOWER(:name) AND id <> :id")
                .bind("name", name)
                .bind("id", id)
                .map((row, meta) -> row.get("total", Long.class) > 0)
                .one()
                .defaultIfEmpty(false);
    }

    public Mono<Franchise> findFranchiseById(Long id) {
        return client.sql("SELECT id, name, created_at, updated_at FROM franchises WHERE id = :id")
                .bind("id", id)
                .map((row, meta) -> mapFranchise(row))
                .one();
    }

    public Mono<Franchise> insertFranchise(String name) {
        return client.sql("""
				INSERT INTO franchises (name)
				VALUES (:name)
				RETURNING id, name, created_at, updated_at
				""")
                .bind("name", name)
                .map((row, meta) -> mapFranchise(row))
                .one();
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

    public Mono<Franchise> updateFranchiseName(Long id, String name) {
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

    public Flux<Franchise> listFranchises(int offset, int limit) {
        return client.sql("""
				SELECT id, name, created_at, updated_at
				FROM franchises
				ORDER BY id
				OFFSET :offset
				LIMIT :limit
				""")
                .bind("offset", offset)
                .bind("limit", limit)
                .map((row, meta) -> mapFranchise(row))
                .all();
    }

    public Mono<Long> countFranchises() {
        return client.sql("SELECT COUNT(1) AS total FROM franchises")
                .map((row, meta) -> row.get("total", Long.class))
                .one()
                .defaultIfEmpty(0L);
    }
}
