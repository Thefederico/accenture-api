package com.accenture.franchise.repositorios;

import java.time.Instant;
import java.time.OffsetDateTime;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import com.accenture.franchise.dtos.BranchDetailResponse;
import com.accenture.franchise.dtos.FranchiseResponse;
import com.accenture.franchise.libreria.QueryFilterPipeline;
import com.accenture.franchise.modelos.Branch;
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

    public Flux<Franchise> listFranchises(Long id, String name, int offset, int limit) {
        return QueryFilterPipeline.from("SELECT id, name, created_at, updated_at FROM franchises")
                .byId("id", id)
                .byName(name)
                .paginate("id", offset, limit)
                .build()
                .bindTo(client)
                .map((row, meta) -> mapFranchise(row))
                .all();
    }

    public Mono<Long> countFranchises(Long id, String name) {
        return QueryFilterPipeline.from("SELECT COUNT(1) AS total FROM franchises")
                .byId("id", id)
                .byName(name)
                .build()
                .bindTo(client)
                .map((row, meta) -> row.get("total", Long.class))
                .one()
                .defaultIfEmpty(0L);
    }

    public Mono<Boolean> branchExistsInFranchise(Long franchiseId, String name) {
        return client.sql("""
				SELECT COUNT(1) AS total
				FROM branches
				WHERE franchise_id = :franchiseId AND LOWER(name) = LOWER(:name)
				""")
                .bind("franchiseId", franchiseId)
                .bind("name", name)
                .map((row, meta) -> row.get("total", Long.class) > 0)
                .one()
                .defaultIfEmpty(false);
    }

    public Mono<Branch> insertBranch(Long franchiseId, String name) {
        return client.sql("""
				INSERT INTO branches (franchise_id, name)
				VALUES (:franchiseId, :name)
				RETURNING id, franchise_id, name, created_at, updated_at
				""")
                .bind("franchiseId", franchiseId)
                .bind("name", name)
                .map((row, meta) -> mapBranch(row))
                .one();
    }

    private Branch mapBranch(Row row) {
        return new Branch(
                row.get("id", Long.class),
                row.get("franchise_id", Long.class),
                row.get("name", String.class),
                toInstant(row, "created_at"),
                toInstant(row, "updated_at")
        );
    }

    public Flux<Branch> listBranchesByFranchiseId(Long franchiseId, String name, int offset, int limit) {
        return QueryFilterPipeline
                .from("SELECT id, franchise_id, name, created_at, updated_at FROM branches")
                .byId("franchise_id", franchiseId)
                .byName(name)
                .paginate("id ASC", offset, limit)
                .build()
                .bindTo(client)
                .map((row, meta) -> mapBranch(row))
                .all();
    }

    public Mono<Long> countBranchesByFranchiseId(Long franchiseId, String name) {
        return QueryFilterPipeline
                .from("SELECT COUNT(1) AS total FROM branches")
                .byId("franchise_id", franchiseId)
                .byName(name)
                .build()
                .bindTo(client)
                .map((row, meta) -> row.get("total", Long.class))
                .one()
                .defaultIfEmpty(0L);
    }

    public Mono<Branch> findBranchById(Long id) {
        return client.sql("""
				SELECT id, franchise_id, name, created_at, updated_at
				FROM branches
				WHERE id = :id
				""")
                .bind("id", id)
                .map((row, meta) -> mapBranch(row))
                .one();
    }

    public Mono<BranchDetailResponse> findBranchDetailById(Long id) {
        return client.sql("""
				SELECT
				    b.id AS branch_id,
				    b.franchise_id AS branch_franchise_id,
				    b.name AS branch_name,
				    b.created_at AS branch_created_at,
				    b.updated_at AS branch_updated_at,
				    f.id AS f_id,
				    f.name AS f_name,
				    f.created_at AS f_created_at,
				    f.updated_at AS f_updated_at
				FROM branches b
				INNER JOIN franchises f ON f.id = b.franchise_id
				WHERE b.id = :id
				""")
                .bind("id", id)
                .map((row, meta) -> new BranchDetailResponse(
                        row.get("branch_id", Long.class),
                        row.get("branch_franchise_id", Long.class),
                        row.get("branch_name", String.class),
                        toInstant(row, "branch_created_at"),
                        toInstant(row, "branch_updated_at"),
                        new FranchiseResponse(
                                row.get("f_id", Long.class),
                                row.get("f_name", String.class),
                                toInstant(row, "f_created_at"),
                                toInstant(row, "f_updated_at")
                        )
                ))
                .one();
    }

    public Mono<Boolean> branchExistsInFranchiseAndIdNot(Long franchiseId, String name, Long id) {
        return client.sql("""
				SELECT COUNT(1) AS total
				FROM branches
				WHERE franchise_id = :franchiseId AND LOWER(name) = LOWER(:name) AND id <> :id
				""")
                .bind("franchiseId", franchiseId)
                .bind("name", name)
                .bind("id", id)
                .map((row, meta) -> row.get("total", Long.class) > 0)
                .one()
                .defaultIfEmpty(false);
    }

    public Mono<Branch> updateBranchName(Long id, String name) {
        return client.sql("""
				UPDATE branches
				SET name = :name, updated_at = NOW()
				WHERE id = :id
				RETURNING id, franchise_id, name, created_at, updated_at
				""")
                .bind("id", id)
                .bind("name", name)
                .map((row, meta) -> mapBranch(row))
                .one();
    }
}
