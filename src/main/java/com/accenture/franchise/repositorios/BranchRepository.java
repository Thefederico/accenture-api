package com.accenture.franchise.repositorios;

import com.accenture.franchise.dtos.BranchDetailResponse;
import com.accenture.franchise.modelos.Branch;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface BranchRepository {

	Mono<Boolean> existsInFranchise(Long franchiseId, String name);

	Mono<Boolean> existsInFranchiseAndIdNot(Long franchiseId, String name, Long id);

	Mono<Branch> insert(Long franchiseId, String name);

	Flux<Branch> listByFranchiseId(Long franchiseId, String name, int offset, int limit);

	Mono<Long> countByFranchiseId(Long franchiseId, String name);

	Mono<Branch> findById(Long id);

	Mono<BranchDetailResponse> findDetailById(Long id);

	Mono<Branch> updateName(Long id, String name);
}
