package com.accenture.franchise.controladores;

import java.util.List;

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
import com.accenture.franchise.dtos.BranchTopProductResponse;
import com.accenture.franchise.dtos.FranchiseDetailResponse;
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
			@Valid @RequestBody FranchiseRequest request) {
		AppLogger.info(FranchiseController.class, "POST /api/v1/franchises name={}", request.name());
		return franchiseService.createFranchise(request.name())
				.map(FranchiseResponse::from)
				.map(body -> ResponseEntity.status(HttpStatus.CREATED).body(body));
	}

	@GetMapping("/franchises")
	public Mono<ResponseEntity<PageResponse<FranchiseResponse>>> listFranchises(
			@RequestParam(defaultValue = "0") int offset,
			@RequestParam(defaultValue = "20") int limit,
			@RequestParam(required = false) String name,
			@RequestParam(required = false) Long id) {
		AppLogger.info(
				FranchiseController.class,
				"GET /api/v1/franchises offset={} limit={} name={} id={}",
				offset,
				limit,
				name,
				id);
		return franchiseService.listFranchises(id, name, offset, limit)
				.map(ResponseEntity::ok);
	}

	@GetMapping("/franchises/{franchiseId}")
	public Mono<ResponseEntity<FranchiseDetailResponse>> getFranchiseDetails(
			@PathVariable Long franchiseId) {
		AppLogger.info(FranchiseController.class, "GET /api/v1/franchises/{}", franchiseId);
		return franchiseService.getFranchiseDetails(franchiseId)
				.map(ResponseEntity::ok);
	}

	@PatchMapping("/franchises/{franchiseId}/name")
	public Mono<ResponseEntity<FranchiseResponse>> updateFranchiseName(
			@PathVariable Long franchiseId,
			@Valid @RequestBody UpdateNameRequest request) {
		AppLogger.info(
				FranchiseController.class,
				"PATCH /api/v1/franchises/{}/name newName={}",
				franchiseId,
				request.name());
		return franchiseService.updateFranchiseName(franchiseId, request.name())
				.map(FranchiseResponse::from)
				.map(ResponseEntity::ok);
	}

	@GetMapping("/franchises/{franchiseId}/top-stock-products")
	public Mono<ResponseEntity<List<BranchTopProductResponse>>> getTopStockProducts(
			@PathVariable Long franchiseId) {
		AppLogger.info(
				FranchiseController.class,
				"GET /api/v1/franchises/{}/top-stock-products",
				franchiseId);
		return franchiseService.getTopStockProductsByFranchise(franchiseId)
				.collectList()
				.map(ResponseEntity::ok);
	}
}
