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
import com.accenture.franchise.errores.ApiErrorResponse;
import com.accenture.franchise.servicios.FranchiseService;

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
public class FranchiseController {

	private final FranchiseService franchiseService;

	public FranchiseController(FranchiseService franchiseService) {
		this.franchiseService = franchiseService;
	}

	@Operation(summary = "Create a new franchise")
	@ApiResponses({
		@ApiResponse(responseCode = "201", description = "Franchise created"),
		@ApiResponse(responseCode = "400", description = "Invalid request",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "409", description = "Franchise already exists",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	@PostMapping("/franchises")
	public Mono<ResponseEntity<FranchiseResponse>> createFranchise(
			@Valid @RequestBody FranchiseRequest request) {
		AppLogger.info(FranchiseController.class, "POST /api/v1/franchises name={}", request.name());
		return franchiseService.createFranchise(request.name())
				.map(FranchiseResponse::from)
				.map(body -> ResponseEntity.status(HttpStatus.CREATED).body(body));
	}

	@Operation(summary = "List franchises with optional filters and pagination")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Franchises retrieved"),
		@ApiResponse(responseCode = "400", description = "Invalid query parameters",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	@GetMapping("/franchises")
	public Mono<ResponseEntity<PageResponse<FranchiseResponse>>> listFranchises(
			@RequestParam(defaultValue = "0") @Min(0) int offset,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int limit,
			@RequestParam(required = false) String name,
			@RequestParam(required = false) @Positive Long id) {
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

	@Operation(summary = "Get franchise details by ID")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Franchise found"),
		@ApiResponse(responseCode = "400", description = "Invalid franchise ID",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "404", description = "Franchise not found",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	@GetMapping("/franchises/{franchiseId}")
	public Mono<ResponseEntity<FranchiseDetailResponse>> getFranchiseDetails(
			@PathVariable @Positive Long franchiseId) {
		AppLogger.info(FranchiseController.class, "GET /api/v1/franchises/{}", franchiseId);
		return franchiseService.getFranchiseDetails(franchiseId)
				.map(ResponseEntity::ok);
	}

	@Operation(summary = "Update franchise name")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Franchise name updated"),
		@ApiResponse(responseCode = "400", description = "Invalid request or franchise ID",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "404", description = "Franchise not found",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "409", description = "Franchise name already exists",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	@PatchMapping("/franchises/{franchiseId}/name")
	public Mono<ResponseEntity<FranchiseResponse>> updateFranchiseName(
			@PathVariable @Positive Long franchiseId,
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

	@Operation(summary = "Get the top-stock product per branch for a franchise")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Top-stock products retrieved"),
		@ApiResponse(responseCode = "400", description = "Invalid franchise ID",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "404", description = "Franchise not found",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	@GetMapping("/franchises/{franchiseId}/top-stock-products")
	public Mono<ResponseEntity<List<BranchTopProductResponse>>> getTopStockProducts(
			@PathVariable @Positive Long franchiseId) {
		AppLogger.info(
				FranchiseController.class,
				"GET /api/v1/franchises/{}/top-stock-products",
				franchiseId);
		return franchiseService.getTopStockProductsByFranchise(franchiseId)
				.collectList()
				.map(ResponseEntity::ok);
	}
}
