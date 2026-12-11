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
import com.accenture.franchise.errores.ApiErrorResponse;
import com.accenture.franchise.servicios.BranchService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1")
public class BranchController {

	private final BranchService branchService;

	public BranchController(BranchService branchService) {
		this.branchService = branchService;
	}

	@Operation(summary = "Add a new branch to a franchise")
	@ApiResponses({
		@ApiResponse(responseCode = "201", description = "Branch created"),
		@ApiResponse(responseCode = "400", description = "Invalid request or franchise ID",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "404", description = "Franchise not found",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "409", description = "Branch already exists in franchise",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	@PostMapping("/franchises/{franchiseId}/branches")
	public Mono<ResponseEntity<BranchResponse>> addBranchToFranchise(
			@PathVariable @Positive Long franchiseId,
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

	@Operation(summary = "List branches of a franchise")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Branches retrieved"),
		@ApiResponse(responseCode = "400", description = "Invalid franchise ID or query parameters",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "404", description = "Franchise not found",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	@GetMapping("/franchises/{franchiseId}/branches")
	public Mono<ResponseEntity<PageResponse<BranchResponse>>> listBranchesByFranchise(
			@PathVariable @Positive Long franchiseId,
			@RequestParam(required = false) String name,
			@RequestParam(defaultValue = "0") @Min(0) int offset,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int limit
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

	@Operation(summary = "Get branch details by ID")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Branch found"),
		@ApiResponse(responseCode = "400", description = "Invalid branch ID",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "404", description = "Branch not found",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	@GetMapping("/branches/{branchId}")
	public Mono<ResponseEntity<BranchDetailResponse>> getBranchById(
			@PathVariable @Positive Long branchId,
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

	@Operation(summary = "Update branch name")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Branch name updated"),
		@ApiResponse(responseCode = "400", description = "Invalid request or branch ID",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "404", description = "Branch not found",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "409", description = "Branch name already exists in franchise",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	@PatchMapping("/branches/{branchId}/name")
	public Mono<ResponseEntity<BranchResponse>> updateBranchName(
			@PathVariable @Positive Long branchId,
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
