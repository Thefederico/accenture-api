package com.accenture.franchise.controladores;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.accenture.franchise.config.AppLogger;
import com.accenture.franchise.dtos.PageResponse;
import com.accenture.franchise.dtos.ProductRequest;
import com.accenture.franchise.dtos.ProductResponse;
import com.accenture.franchise.dtos.UpdateNameRequest;
import com.accenture.franchise.dtos.UpdateStockRequest;
import com.accenture.franchise.errores.ApiErrorResponse;
import com.accenture.franchise.servicios.ProductService;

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
public class ProductController {

	private final ProductService productService;

	public ProductController(ProductService productService) {
		this.productService = productService;
	}

	@Operation(summary = "Add a new product to a branch")
	@ApiResponses({
		@ApiResponse(responseCode = "201", description = "Product created"),
		@ApiResponse(responseCode = "400", description = "Invalid request or branch ID",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "404", description = "Branch not found",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "409", description = "Product already exists in branch",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	@PostMapping("/branches/{branchId}/products")
	public Mono<ResponseEntity<ProductResponse>> addProductToBranch(
			@PathVariable @Positive Long branchId,
			@Valid @RequestBody ProductRequest request
	) {
		AppLogger.info(
				ProductController.class,
				"POST /api/v1/branches/{}/products name={} stock={}",
				branchId,
				request.name(),
				request.stock());
		return productService.addProductToBranch(branchId, request.name(), request.stock())
				.map(ProductResponse::from)
				.map(body -> ResponseEntity.status(HttpStatus.CREATED).body(body));
	}

	@Operation(summary = "List products of a branch")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Products retrieved"),
		@ApiResponse(responseCode = "400", description = "Invalid branch ID or query parameters",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "404", description = "Branch not found",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	@GetMapping("/branches/{branchId}/products")
	public Mono<ResponseEntity<PageResponse<ProductResponse>>> listProductsByBranch(
			@PathVariable @Positive Long branchId,
			@RequestParam(required = false) String name,
			@RequestParam(defaultValue = "0") @Min(0) int offset,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int limit
	) {
		AppLogger.info(
				ProductController.class,
				"GET /api/v1/branches/{}/products name={} offset={} limit={}",
				branchId,
				name,
				offset,
				limit);
		return productService.listProductsByBranch(branchId, name, offset, limit)
				.map(ResponseEntity::ok);
	}

	@Operation(summary = "Remove a product from a branch")
	@ApiResponses({
		@ApiResponse(responseCode = "204", description = "Product removed", content = @Content),
		@ApiResponse(responseCode = "400", description = "Invalid branch or product ID",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "404", description = "Branch or product not found in branch",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	@DeleteMapping("/branches/{branchId}/products/{productId}")
	public Mono<ResponseEntity<Void>> removeProductFromBranch(
			@PathVariable @Positive Long branchId,
			@PathVariable @Positive Long productId
	) {
		AppLogger.info(
				ProductController.class,
				"DELETE /api/v1/branches/{}/products/{}",
				branchId,
				productId);
		return productService.removeProductFromBranch(branchId, productId)
				.thenReturn(ResponseEntity.noContent().build());
	}

	@Operation(summary = "Update product stock")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Product stock updated"),
		@ApiResponse(responseCode = "400", description = "Invalid request or product ID",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "404", description = "Product not found",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	@PatchMapping("/products/{productId}/stock")
	public Mono<ResponseEntity<ProductResponse>> updateProductStock(
			@PathVariable @Positive Long productId,
			@Valid @RequestBody UpdateStockRequest request
	) {
		AppLogger.info(
				ProductController.class,
				"PATCH /api/v1/products/{}/stock stock={}",
				productId,
				request.stock());
		return productService.updateProductStock(productId, request.stock())
				.map(ProductResponse::from)
				.map(ResponseEntity::ok);
	}

	@Operation(summary = "Update product name")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Product name updated"),
		@ApiResponse(responseCode = "400", description = "Invalid request or product ID",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "404", description = "Product not found",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
		@ApiResponse(responseCode = "409", description = "Product name already exists in branch",
				content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
	})
	@PatchMapping("/products/{productId}/name")
	public Mono<ResponseEntity<ProductResponse>> updateProductName(
			@PathVariable @Positive Long productId,
			@Valid @RequestBody UpdateNameRequest request
	) {
		AppLogger.info(
				ProductController.class,
				"PATCH /api/v1/products/{}/name newName={}",
				productId,
				request.name());
		return productService.updateProductName(productId, request.name())
				.map(ProductResponse::from)
				.map(ResponseEntity::ok);
	}
}
