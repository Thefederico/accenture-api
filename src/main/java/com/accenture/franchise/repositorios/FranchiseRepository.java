package com.accenture.franchise.repositorios;

import com.accenture.franchise.modelos.Franchise;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface FranchiseRepository {

	Mono<Boolean> existsByName(String name);

	Mono<Boolean> existsByNameAndIdNot(String name, Long id);

	Mono<Franchise> findById(Long id);

	Mono<Franchise> insert(String name);

	Mono<Franchise> updateName(Long id, String name);

	Flux<Franchise> list(Long id, String name, int offset, int limit);

	Mono<Long> count(Long id, String name);
}
