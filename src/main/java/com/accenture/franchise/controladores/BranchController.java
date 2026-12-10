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
import com.accenture.franchise.dtos.BranchDetailResponse;
import com.accenture.franchise.dtos.BranchRequest;
import com.accenture.franchise.dtos.BranchResponse;
import com.accenture.franchise.dtos.PageResponse;
import com.accenture.franchise.dtos.UpdateNameRequest;
import com.accenture.franchise.servicios.BranchService;

import jakarta.validation.Valid;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1")
public class BranchController {

	private final BranchService branchService;

	public BranchController(BranchService branchService) {
		this.branchService = branchService;
	}

	@PostMapping("/franchises/{franchiseId}/branches")
	public Mono<ResponseEntity<BranchResponse>> addBranchToFranchise(
			@PathVariable Long franchiseId,
			@Valid @RequestBody BranchRequest request
	) {
		AppLogger.info(
				BranchController.class,
				"POST /api/v1/franchises/{}/branches name={}",
				franchiseId,
				request.name());
		return branchService.addBranchToFranchise(franchiseId, request.name())
				.map(BranchResponse::from)
				.map(body -> ResponseEntity.status(HttpStatus.CREATED).body(body));
	}

	@GetMapping("/franchises/{franchiseId}/branches")
	public Mono<ResponseEntity<PageResponse<BranchResponse>>> listBranchesByFranchise(
			@PathVariable Long franchiseId,
			@RequestParam(required = false) String name,
			@RequestParam(defaultValue = "0") int offset,
			@RequestParam(defaultValue = "20") int limit
	) {
		AppLogger.info(
				BranchController.class,
				"GET /api/v1/franchises/{}/branches name={} offset={} limit={}",
				franchiseId,
				name,
				offset,
				limit);
		return branchService.listBranchesByFranchise(franchiseId, name, offset, limit)
				.map(ResponseEntity::ok);
	}

	@GetMapping("/branches/{branchId}")
	public Mono<ResponseEntity<BranchDetailResponse>> getBranchById(
			@PathVariable Long branchId,
			@RequestParam(defaultValue = "false") boolean includeFranchise
	) {
		AppLogger.info(
				BranchController.class,
				"GET /api/v1/branches/{} includeFranchise={}",
				branchId,
				includeFranchise);
		return branchService.getBranchById(branchId, includeFranchise)
				.map(ResponseEntity::ok);
	}

	@PatchMapping("/branches/{branchId}/name")
	public Mono<ResponseEntity<BranchResponse>> updateBranchName(
			@PathVariable Long branchId,
			@Valid @RequestBody UpdateNameRequest request
	) {
		AppLogger.info(
				BranchController.class,
				"PATCH /api/v1/branches/{}/name newName={}",
				branchId,
				request.name());
		return branchService.updateBranchName(branchId, request.name())
				.map(BranchResponse::from)
				.map(ResponseEntity::ok);
	}
}
