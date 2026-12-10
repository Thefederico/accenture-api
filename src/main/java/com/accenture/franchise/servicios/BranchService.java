package com.accenture.franchise.servicios;

import java.util.List;

import org.springframework.stereotype.Service;

import com.accenture.franchise.config.AppLogger;
import com.accenture.franchise.dtos.BranchDetailResponse;
import com.accenture.franchise.dtos.BranchResponse;
import com.accenture.franchise.dtos.PageResponse;
import com.accenture.franchise.errores.DuplicateResourceException;
import com.accenture.franchise.errores.ResourceNotFoundException;
import com.accenture.franchise.modelos.Branch;
import com.accenture.franchise.repositorios.DbQuerys;

import reactor.core.publisher.Mono;

@Service
public class BranchService {

	private final DbQuerys dbQuerys;

	public BranchService(DbQuerys dbQuerys) {
		this.dbQuerys = dbQuerys;
	}

	public Mono<Branch> addBranchToFranchise(Long franchiseId, String name) {
		String cleanName = name.trim();
		AppLogger.info(BranchService.class, "Adding branch name={} to franchiseId={}", cleanName, franchiseId);

		return dbQuerys.findFranchiseById(franchiseId)
				.switchIfEmpty(Mono.defer(() -> {
					AppLogger.warn(BranchService.class, "Franchise not found id={}", franchiseId);
					return Mono.error(new ResourceNotFoundException("Franchise not found with id: " + franchiseId));
				}))
				.flatMap(franchise -> dbQuerys.branchExistsInFranchise(franchise.getId(), cleanName)
						.flatMap(exists -> {
							if (Boolean.TRUE.equals(exists)) {
								AppLogger.warn(
										BranchService.class,
										"Branch already exists name={} in franchiseId={}",
										cleanName,
										franchiseId);
								return Mono.error(new DuplicateResourceException(
										"Branch already exists in franchise " + franchiseId + " with name: " + cleanName));
							} else {
								return dbQuerys.insertBranch(franchise.getId(), cleanName)
										.doOnSuccess(saved -> AppLogger.info(
												BranchService.class,
												"Branch created id={} franchiseId={} name={}",
												saved.getId(),
												saved.getFranchiseId(),
												saved.getName()));
							}
						}));
	}

	public Mono<PageResponse<BranchResponse>> listBranchesByFranchise(
			Long franchiseId,
			String name,
			int offset,
			int limit
	) {
		int safeOffset = Math.max(offset, 0);
		int safeLimit = Math.min(Math.max(limit, 1), 100);

		AppLogger.info(
				BranchService.class,
				"Listing branches franchiseId={} name={} offset={} limit={}",
				franchiseId,
				name,
				safeOffset,
				safeLimit);

		return dbQuerys.findFranchiseById(franchiseId)
				.switchIfEmpty(Mono.defer(() -> {
					AppLogger.warn(BranchService.class, "Franchise not found id={}", franchiseId);
					return Mono.error(new ResourceNotFoundException("Franchise not found with id: " + franchiseId));
				}))
				.flatMap(franchise -> Mono.zip(
						dbQuerys.listBranchesByFranchiseId(franchise.getId(), name, safeOffset, safeLimit).collectList(),
						dbQuerys.countBranchesByFranchiseId(franchise.getId(), name)
				))
				.map(tuple -> {
					List<BranchResponse> items = tuple.getT1().stream()
							.map(BranchResponse::from)
							.toList();
					long total = tuple.getT2();
					return PageResponse.of(items, safeOffset, safeLimit, total);
				});
	}

	public Mono<BranchDetailResponse> getBranchById(Long branchId, boolean includeFranchise) {
		AppLogger.info(
				BranchService.class,
				"Getting branch id={} includeFranchise={}",
				branchId,
				includeFranchise);

		Mono<BranchDetailResponse> query;
		if (includeFranchise) {
			query = dbQuerys.findBranchDetailById(branchId);
		} else {
			query = dbQuerys.findBranchById(branchId).map(BranchDetailResponse::from);
		}

		return query.switchIfEmpty(Mono.defer(() -> {
			AppLogger.warn(BranchService.class, "Branch not found id={}", branchId);
			return Mono.error(new ResourceNotFoundException("Branch not found with id: " + branchId));
		}));
	}

	public Mono<Branch> updateBranchName(Long branchId, String newName) {
		String cleanName = newName.trim();
		AppLogger.info(BranchService.class, "Updating branch id={} to name={}", branchId, cleanName);

		return dbQuerys.findBranchById(branchId)
				.switchIfEmpty(Mono.defer(() -> {
					AppLogger.warn(BranchService.class, "Branch not found id={}", branchId);
					return Mono.error(new ResourceNotFoundException("Branch not found with id: " + branchId));
				}))
				.flatMap(existing -> dbQuerys
						.branchExistsInFranchiseAndIdNot(existing.getFranchiseId(), cleanName, existing.getId())
						.flatMap(exists -> {
							if (Boolean.TRUE.equals(exists)) {
								AppLogger.warn(
										BranchService.class,
										"Branch already exists name={} in franchiseId={}",
										cleanName,
										existing.getFranchiseId());
								return Mono.error(new DuplicateResourceException(
										"Branch already exists in franchise " + existing.getFranchiseId()
												+ " with name: " + cleanName));
							} else {
								if (existing.getName().equals(cleanName)) {
									AppLogger.debug(BranchService.class, "Branch name unchanged id={}", branchId);
									return Mono.just(existing);
								}
								return dbQuerys.updateBranchName(existing.getId(), cleanName)
										.doOnSuccess(updated -> AppLogger.info(
												BranchService.class,
												"Branch updated id={} name={}",
												updated.getId(),
												updated.getName()));
							}
						}));
	}
}
