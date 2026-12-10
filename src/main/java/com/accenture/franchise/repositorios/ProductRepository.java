package com.accenture.franchise.repositorios;

import com.accenture.franchise.modelos.Product;

import reactor.core.publisher.Mono;

public interface ProductRepository {

	Mono<Boolean> existsInBranch(Long branchId, String name);

	Mono<Product> insert(Long branchId, String name, Integer stock);

	Mono<Product> findById(Long id);

	Mono<Boolean> deleteByIdAndBranchId(Long id, Long branchId);

	Mono<Product> updateStock(Long id, Integer stock);
}
