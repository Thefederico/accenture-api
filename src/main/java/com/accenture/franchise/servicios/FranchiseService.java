package com.accenture.franchise.servicios;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.accenture.franchise.errores.DuplicateResourceException;
import com.accenture.franchise.modelos.Franchise;
import com.accenture.franchise.repositorios.DbQuerys;

import reactor.core.publisher.Mono;

// TODO: dividir lógica de Branch y Product en servicios separados durante el refactor por dominio.
@Service
public class FranchiseService {

	private static final Logger log = LoggerFactory.getLogger(FranchiseService.class);

	private final DbQuerys dbQuerys;

	public FranchiseService(DbQuerys dbQuerys) {
		this.dbQuerys = dbQuerys;
	}

	public Mono<Franchise> createFranchise(String name) {
		String cleanName = name.trim();
		log.info("Creating franchise name={}", cleanName);

		return dbQuerys.franchiseExistsByName(cleanName)
				.flatMap(exists -> {
					if (Boolean.TRUE.equals(exists)) {
						log.warn("Franchise already exists name={}", cleanName);
						return Mono.error(new DuplicateResourceException(
								"Franchise already exists with name: " + cleanName));
					} else {
						return dbQuerys.insertFranchise(cleanName);
					}
				});
	}

	public Mono<String> updateFranchiseName(Long id, String name) {
		String cleanName = name.trim();
		log.info("Updating franchise id={} to name={}", id, cleanName);

		return dbQuerys.franchiseExistsByName(cleanName)
				.flatMap(exists -> {
					if (Boolean.TRUE.equals(exists)) {
						log.warn("Franchise already exists name={}", cleanName);
						return Mono.error(new DuplicateResourceException(
								"Franchise already exists with name: " + cleanName));
					} else {
						return dbQuerys.updateFranchiseName(id, cleanName);
					}
				});
	}
}
