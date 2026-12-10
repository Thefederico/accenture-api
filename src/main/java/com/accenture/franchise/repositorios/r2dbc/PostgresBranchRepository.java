package com.accenture.franchise.repositorios.r2dbc;

import java.time.Instant;
import java.time.OffsetDateTime;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import com.accenture.franchise.dtos.BranchDetailResponse;
import com.accenture.franchise.dtos.FranchiseResponse;
import com.accenture.franchise.libreria.QueryFilterPipeline;
import com.accenture.franchise.modelos.Branch;
import com.accenture.franchise.repositorios.BranchRepository;

import io.r2dbc.spi.Row;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public class PostgresBranchRepository implements BranchRepository {

	private final DatabaseClient client;

	public PostgresBranchRepository(DatabaseClient client) {
		this.client = client;
	}

	@Override
	public Mono<Boolean> existsInFranchise(Long franchiseId, String name) {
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

	@Override
	public Mono<Boolean> existsInFranchiseAndIdNot(Long franchiseId, String name, Long id) {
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

	@Override
	public Mono<Branch> insert(Long franchiseId, String name) {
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

	@Override
	public Flux<Branch> listByFranchiseId(Long franchiseId, String name, int offset, int limit) {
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

	@Override
	public Mono<Long> countByFranchiseId(Long franchiseId, String name) {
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

	@Override
	public Mono<Branch> findById(Long id) {
		return client.sql("""
				SELECT id, franchise_id, name, created_at, updated_at
				FROM branches
				WHERE id = :id
				""")
				.bind("id", id)
				.map((row, meta) -> mapBranch(row))
				.one();
	}

	@Override
	public Mono<BranchDetailResponse> findDetailById(Long id) {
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

	@Override
	public Mono<Branch> updateName(Long id, String name) {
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

	private Branch mapBranch(Row row) {
		return new Branch(
				row.get("id", Long.class),
				row.get("franchise_id", Long.class),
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
