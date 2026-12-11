package com.accenture.franchise.repositorios;

import com.accenture.franchise.dtos.BranchTopProductResponse;
import com.accenture.franchise.modelos.Product;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ProductRepository {

	Mono<Boolean> existsInBranch(Long branchId, String name);

	Mono<Boolean> existsInBranchAndIdNot(Long branchId, String name, Long id);

	Mono<Product> insert(Long branchId, String name, Integer stock);

	Flux<Product> listByBranchId(Long branchId, String name, int offset, int limit);

	Mono<Long> countByBranchId(Long branchId, String name);

	Mono<Product> findById(Long id);

	Mono<Boolean> deleteByIdAndBranchId(Long id, Long branchId);

	Mono<Product> updateStock(Long id, Integer stock);

	Mono<Product> updateName(Long id, String name);

	Flux<BranchTopProductResponse> findTopStockProductsByFranchiseId(Long franchiseId);
}
