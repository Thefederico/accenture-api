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
import com.accenture.franchise.servicios.ProductService;

import jakarta.validation.Valid;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1")
public class ProductController {

	private final ProductService productService;

	public ProductController(ProductService productService) {
		this.productService = productService;
	}

	@PostMapping("/branches/{branchId}/products")
	public Mono<ResponseEntity<ProductResponse>> addProductToBranch(
			@PathVariable Long branchId,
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

	@GetMapping("/branches/{branchId}/products")
	public Mono<ResponseEntity<PageResponse<ProductResponse>>> listProductsByBranch(
			@PathVariable Long branchId,
			@RequestParam(required = false) String name,
			@RequestParam(defaultValue = "0") int offset,
			@RequestParam(defaultValue = "20") int limit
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

	@DeleteMapping("/branches/{branchId}/products/{productId}")
	public Mono<ResponseEntity<Void>> removeProductFromBranch(
			@PathVariable Long branchId,
			@PathVariable Long productId
	) {
		AppLogger.info(
				ProductController.class,
				"DELETE /api/v1/branches/{}/products/{}",
				branchId,
				productId);
		return productService.removeProductFromBranch(branchId, productId)
				.thenReturn(ResponseEntity.noContent().build());
	}

	@PatchMapping("/products/{productId}/stock")
	public Mono<ResponseEntity<ProductResponse>> updateProductStock(
			@PathVariable Long productId,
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

	@PatchMapping("/products/{productId}/name")
	public Mono<ResponseEntity<ProductResponse>> updateProductName(
			@PathVariable Long productId,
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
