package com.accenture.franchise.servicios;

import java.util.List;

import org.springframework.stereotype.Service;

import com.accenture.franchise.config.AppLogger;
import com.accenture.franchise.dtos.FranchiseDetailResponse;
import com.accenture.franchise.dtos.FranchiseResponse;
import com.accenture.franchise.dtos.PageResponse;
import com.accenture.franchise.errores.DuplicateResourceException;
import com.accenture.franchise.errores.ResourceNotFoundException;
import com.accenture.franchise.modelos.Franchise;
import com.accenture.franchise.repositorios.DbQuerys;

import reactor.core.publisher.Mono;

@Service
public class FranchiseService {

    private final DbQuerys dbQuerys;

    public FranchiseService(DbQuerys dbQuerys) {
        this.dbQuerys = dbQuerys;
    }

    public Mono<Franchise> createFranchise(String name) {
        String cleanName = name.trim();
        AppLogger.info(FranchiseService.class, "Creating franchise name={}", cleanName);

        return dbQuerys.franchiseExistsByName(cleanName)
                .flatMap(exists -> {
                    if (Boolean.TRUE.equals(exists)) {
                        AppLogger.warn(FranchiseService.class, "Franchise already exists name={}", cleanName);
                        return Mono.error(new DuplicateResourceException(
                                "Franchise already exists with name: " + cleanName));
                    } else {
                        return dbQuerys.insertFranchise(cleanName)
                                .doOnSuccess(saved -> AppLogger.info(
                                        FranchiseService.class,
                                        "Franchise created id={} name={}",
                                        saved.getId(),
                                        saved.getName()));
                    }
                });
    }

    public Mono<Franchise> updateFranchiseName(Long id, String name) {
        String cleanName = name.trim();
        AppLogger.info(FranchiseService.class, "Updating franchise id={} to name={}", id, cleanName);

        return dbQuerys.findFranchiseById(id)
                .switchIfEmpty(Mono.defer(() -> {
                    AppLogger.warn(FranchiseService.class, "Franchise not found id={}", id);
                    return Mono.error(new ResourceNotFoundException("Franchise not found with id: " + id));
                }))
                .flatMap(existing -> dbQuerys.franchiseExistsByNameAndIdNot(cleanName, existing.getId())
                        .flatMap(exists -> {
                            if (Boolean.TRUE.equals(exists)) {
                                AppLogger.warn(FranchiseService.class, "Franchise already exists name={}", cleanName);
                                return Mono.error(new DuplicateResourceException(
                                        "Franchise already exists with name: " + cleanName));
                            } else {
                                if (existing.getName().equals(cleanName)) {
                                    AppLogger.debug(FranchiseService.class, "Franchise name unchanged id={}", id);
                                    return Mono.just(existing);
                                }
                                return dbQuerys.updateFranchiseName(existing.getId(), cleanName)
                                        .doOnSuccess(updated -> AppLogger.info(
                                                FranchiseService.class,
                                                "Franchise updated id={} name={}",
                                                updated.getId(),
                                                updated.getName()));
                            }
                        }));
    }

    public Mono<PageResponse<FranchiseResponse>> listFranchises(Long id, String name, int offset, int limit) {
        int safeOffset = Math.max(offset, 0);
        int safeLimit = Math.min(Math.max(limit, 1), 100);

        AppLogger.info(
                FranchiseService.class,
                "Listing franchises id={} name={} offset={} limit={}",
                id,
                name,
                safeOffset,
                safeLimit);

        return Mono.zip(
                dbQuerys.listFranchises(id, name, safeOffset, safeLimit).collectList(),
                dbQuerys.countFranchises(id, name)
        ).map(tuple -> {
            List<FranchiseResponse> items = tuple.getT1().stream()
                    .map(FranchiseResponse::from)
                    .toList();
            long total = tuple.getT2();
            return PageResponse.of(items, safeOffset, safeLimit, total);
        });
    }

    public Mono<FranchiseDetailResponse> getFranchiseDetails(Long id) {
        AppLogger.info(FranchiseService.class, "Retrieving franchise details id={}", id);
        return dbQuerys.findFranchiseById(id)
                .switchIfEmpty(Mono.defer(() -> {
                    AppLogger.warn(FranchiseService.class, "Franchise not found id={}", id);
                    return Mono.error(new ResourceNotFoundException("Franchise not found with id: " + id));
                }))
                .flatMap(franchise -> dbQuerys.countBranchesByFranchiseId(franchise.getId(), null)
                        .map(branchCount -> FranchiseDetailResponse.from(franchise, branchCount)));
    }
}
