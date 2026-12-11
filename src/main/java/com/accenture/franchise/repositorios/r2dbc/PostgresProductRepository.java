package com.accenture.franchise.repositorios.r2dbc;

import java.time.Instant;
import java.time.OffsetDateTime;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;

import com.accenture.franchise.dtos.BranchTopProductResponse;
import com.accenture.franchise.libreria.QueryFilterPipeline;
import com.accenture.franchise.modelos.Product;
import com.accenture.franchise.repositorios.ProductRepository;

import io.r2dbc.spi.Row;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public class PostgresProductRepository implements ProductRepository {

	private final DatabaseClient client;

	public PostgresProductRepository(DatabaseClient client) {
		this.client = client;
	}

	@Override
	public Mono<Boolean> existsInBranch(Long branchId, String name) {
		return client.sql("""
				SELECT COUNT(1) AS total
				FROM products
				WHERE branch_id = :branchId AND LOWER(name) = LOWER(:name)
				""")
				.bind("branchId", branchId)
				.bind("name", name)
				.map((row, meta) -> row.get("total", Long.class) > 0)
				.one()
				.defaultIfEmpty(false);
	}

	@Override
	public Mono<Boolean> existsInBranchAndIdNot(Long branchId, String name, Long id) {
		return client.sql("""
				SELECT COUNT(1) AS total
				FROM products
				WHERE branch_id = :branchId AND LOWER(name) = LOWER(:name) AND id <> :id
				""")
				.bind("branchId", branchId)
				.bind("name", name)
				.bind("id", id)
				.map((row, meta) -> row.get("total", Long.class) > 0)
				.one()
				.defaultIfEmpty(false);
	}

	@Override
	public Mono<Product> insert(Long branchId, String name, Integer stock) {
		return client.sql("""
				INSERT INTO products (branch_id, name, stock)
				VALUES (:branchId, :name, :stock)
				RETURNING id, branch_id, name, stock, created_at, updated_at
				""")
				.bind("branchId", branchId)
				.bind("name", name)
				.bind("stock", stock)
				.map((row, meta) -> mapProduct(row))
				.one();
	}

	@Override
	public Flux<Product> listByBranchId(Long branchId, String name, int offset, int limit) {
		return QueryFilterPipeline
				.from("SELECT id, branch_id, name, stock, created_at, updated_at FROM products")
				.byId("branch_id", branchId)
				.byName(name)
				.paginate("id ASC", offset, limit)
				.build()
				.bindTo(client)
				.map((row, meta) -> mapProduct(row))
				.all();
	}

	@Override
	public Mono<Long> countByBranchId(Long branchId, String name) {
		return QueryFilterPipeline
				.from("SELECT COUNT(1) AS total FROM products")
				.byId("branch_id", branchId)
				.byName(name)
				.build()
				.bindTo(client)
				.map((row, meta) -> row.get("total", Long.class))
				.one()
				.defaultIfEmpty(0L);
	}

	@Override
	public Mono<Product> findById(Long id) {
		if (id == null) {
			return Mono.empty();
		}
		return client.sql("""
				SELECT id, branch_id, name, stock, created_at, updated_at
				FROM products
				WHERE id = :id
				""")
				.bind("id", id)
				.map((row, meta) -> mapProduct(row))
				.one();
	}

	@Override
	public Mono<Boolean> deleteByIdAndBranchId(Long id, Long branchId) {
		return client.sql("""
				DELETE FROM products
				WHERE id = :id AND branch_id = :branchId
				""")
				.bind("id", id)
				.bind("branchId", branchId)
				.fetch()
				.rowsUpdated()
				.map(rows -> rows > 0)
				.defaultIfEmpty(false);
	}

	@Override
	public Mono<Product> updateStock(Long id, Integer stock) {
		return client.sql("""
				UPDATE products
				SET stock = :stock, updated_at = NOW()
				WHERE id = :id
				RETURNING id, branch_id, name, stock, created_at, updated_at
				""")
				.bind("id", id)
				.bind("stock", stock)
				.map((row, meta) -> mapProduct(row))
				.one();
	}

	@Override
	public Mono<Product> updateName(Long id, String name) {
		return client.sql("""
				UPDATE products
				SET name = :name, updated_at = NOW()
				WHERE id = :id
				RETURNING id, branch_id, name, stock, created_at, updated_at
				""")
				.bind("id", id)
				.bind("name", name)
				.map((row, meta) -> mapProduct(row))
				.one();
	}

	@Override
	public Flux<BranchTopProductResponse> findTopStockProductsByFranchiseId(Long franchiseId) {
		return client.sql("""
				SELECT DISTINCT ON (b.id)
				    b.id AS branch_id,
				    b.name AS branch_name,
				    p.id AS product_id,
				    p.name AS product_name,
				    p.stock AS stock
				FROM branches b
				INNER JOIN products p ON p.branch_id = b.id
				WHERE b.franchise_id = :franchiseId
				ORDER BY b.id ASC, p.stock DESC, p.id ASC
				""")
				.bind("franchiseId", franchiseId)
				.map((row, meta) -> new BranchTopProductResponse(
						row.get("branch_id", Long.class),
						row.get("branch_name", String.class),
						row.get("product_id", Long.class),
						row.get("product_name", String.class),
						row.get("stock", Integer.class)
				))
				.all();
	}

	private Product mapProduct(Row row) {
		return new Product(
				row.get("id", Long.class),
				row.get("branch_id", Long.class),
				row.get("name", String.class),
				row.get("stock", Integer.class),
				toInstant(row, "created_at"),
				toInstant(row, "updated_at")
		);
	}

	private Instant toInstant(Row row, String column) {
		OffsetDateTime value = row.get(column, OffsetDateTime.class);
		return value != null ? value.toInstant() : null;
	}
}
