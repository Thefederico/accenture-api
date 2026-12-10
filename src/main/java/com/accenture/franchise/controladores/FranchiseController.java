package com.accenture.franchise.controladores;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.accenture.franchise.config.AppLogger;
import com.accenture.franchise.dtos.FranchiseRequest;
import com.accenture.franchise.dtos.FranchiseResponse;
import com.accenture.franchise.dtos.PageResponse;
import com.accenture.franchise.dtos.UpdateNameRequest;
import com.accenture.franchise.servicios.FranchiseService;

import jakarta.validation.Valid;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1")
public class FranchiseController {

	private final FranchiseService franchiseService;

	public FranchiseController(FranchiseService franchiseService) {
		this.franchiseService = franchiseService;
	}

	@PostMapping("/franchises")
	public Mono<ResponseEntity<FranchiseResponse>> createFranchise(
			@Valid @RequestBody FranchiseRequest request
	) {
		AppLogger.info(FranchiseController.class, "POST /api/v1/franchises name={}", request.name());
		return franchiseService.createFranchise(request.name())
				.map(FranchiseResponse::from)
				.map(body -> ResponseEntity.status(HttpStatus.CREATED).body(body));
	}

	@GetMapping("/franchises")
	public Mono<ResponseEntity<PageResponse<FranchiseResponse>>> listFranchises(
			@RequestParam(required = false) Long id,
			@RequestParam(required = false) String name,
			@RequestParam(defaultValue = "0") int offset,
			@RequestParam(defaultValue = "20") int limit
	) {
		AppLogger.info(
				FranchiseController.class,
				"GET /api/v1/franchises id={} name={} offset={} limit={}",
				id,
				name,
				offset,
				limit);
		return franchiseService.listFranchises(id, name, offset, limit)
				.map(ResponseEntity::ok);
	}

	@PatchMapping("/franchises/{franchiseId}/name")
	public Mono<ResponseEntity<FranchiseResponse>> updateFranchiseName(
			@PathVariable Long franchiseId,
			@Valid @RequestBody UpdateNameRequest request
	) {
		AppLogger.info(
				FranchiseController.class,
				"PATCH /api/v1/franchises/{}/name newName={}",
				franchiseId,
				request.name());
		return franchiseService.updateFranchiseName(franchiseId, request.name())
				.map(FranchiseResponse::from)
				.map(ResponseEntity::ok);
	}
}
