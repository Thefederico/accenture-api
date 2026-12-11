package com.accenture.franchise.servicios;

import java.util.List;

import org.springframework.stereotype.Service;

import com.accenture.franchise.config.AppLogger;
import com.accenture.franchise.dtos.PageResponse;
import com.accenture.franchise.dtos.ProductResponse;
import com.accenture.franchise.errores.DuplicateResourceException;
import com.accenture.franchise.errores.ResourceNotFoundException;
import com.accenture.franchise.modelos.Product;
import com.accenture.franchise.repositorios.BranchRepository;
import com.accenture.franchise.repositorios.ProductRepository;

import reactor.core.publisher.Mono;

@Service
public class ProductService {

	private final ProductRepository productRepository;
	private final BranchRepository branchRepository;

	public ProductService(
			ProductRepository productRepository,
			BranchRepository branchRepository
	) {
		this.productRepository = productRepository;
		this.branchRepository = branchRepository;
	}

	public Mono<Product> addProductToBranch(Long branchId, String name, Integer stock) {
		String cleanName = name.trim();
		AppLogger.info(
				ProductService.class,
				"Adding product name={} stock={} to branchId={}",
				cleanName,
				stock,
				branchId);

		return branchRepository.findById(branchId)
				.switchIfEmpty(Mono.defer(() -> {
					AppLogger.warn(ProductService.class, "Branch not found id={}", branchId);
					return Mono.error(new ResourceNotFoundException("Branch not found with id: " + branchId));
				}))
				.flatMap(branch -> productRepository.existsInBranch(branch.getId(), cleanName)
						.flatMap(exists -> {
							if (Boolean.TRUE.equals(exists)) {
								AppLogger.warn(
										ProductService.class,
										"Product already exists name={} in branchId={}",
										cleanName,
										branchId);
								return Mono.error(new DuplicateResourceException(
										"Product already exists in branch " + branchId + " with name: " + cleanName));
							}
							return productRepository.insert(branch.getId(), cleanName, stock)
									.doOnSuccess(saved -> AppLogger.info(
											ProductService.class,
											"Product created id={} branchId={} name={} stock={}",
											saved.getId(),
											saved.getBranchId(),
											saved.getName(),
											saved.getStock()));
						}));
	}

	public Mono<Void> removeProductFromBranch(Long branchId, Long productId) {
		AppLogger.info(ProductService.class, "Removing productId={} from branchId={}", productId, branchId);

		return branchRepository.findById(branchId)
				.switchIfEmpty(Mono.defer(() -> {
					AppLogger.warn(ProductService.class, "Branch not found id={}", branchId);
					return Mono.error(new ResourceNotFoundException("Branch not found with id: " + branchId));
				}))
				.flatMap(branch -> productRepository.deleteByIdAndBranchId(productId, branch.getId()))
				.flatMap(deleted -> {
					if (Boolean.FALSE.equals(deleted)) {
						AppLogger.warn(
								ProductService.class,
								"Product not found id={} in branchId={}",
								productId,
								branchId);
						return Mono.error(new ResourceNotFoundException(
								"Product not found with id: " + productId + " in branch: " + branchId));
					}
					AppLogger.info(ProductService.class, "Product deleted id={} branchId={}", productId, branchId);
					return Mono.empty();
				});
	}

	public Mono<Product> updateProductStock(Long productId, Integer stock) {
		AppLogger.info(ProductService.class, "Updating product stock productId={} stock={}", productId, stock);

		return productRepository.findById(productId)
				.switchIfEmpty(Mono.defer(() -> {
					AppLogger.warn(ProductService.class, "Product not found id={}", productId);
					return Mono.error(new ResourceNotFoundException("Product not found with id: " + productId));
				}))
				.flatMap(product -> productRepository.updateStock(product.getId(), stock)
						.doOnSuccess(updated -> AppLogger.info(
								ProductService.class,
								"Product stock updated id={} stock={}",
								updated.getId(),
								updated.getStock())));
	}

	public Mono<Product> updateProductName(Long productId, String name) {
		String cleanName = name.trim();
		AppLogger.info(ProductService.class, "Updating product name productId={} to name={}", productId, cleanName);

		return productRepository.findById(productId)
				.switchIfEmpty(Mono.defer(() -> {
					AppLogger.warn(ProductService.class, "Product not found id={}", productId);
					return Mono.error(new ResourceNotFoundException("Product not found with id: " + productId));
				}))
				.flatMap(product -> productRepository.existsInBranchAndIdNot(product.getBranchId(), cleanName, product.getId())
						.flatMap(exists -> {
							if (Boolean.TRUE.equals(exists)) {
								AppLogger.warn(
										ProductService.class,
										"Product already exists name={} in branchId={}",
										cleanName,
										product.getBranchId());
								return Mono.error(new DuplicateResourceException(
										"Product already exists in branch " + product.getBranchId() + " with name: " + cleanName));
							}
							return productRepository.updateName(product.getId(), cleanName)
									.doOnSuccess(updated -> AppLogger.info(
											ProductService.class,
											"Product name updated id={} name={}",
											updated.getId(),
											updated.getName()));
						}));
	}

	public Mono<PageResponse<ProductResponse>> listProductsByBranch(
			Long branchId,
			String name,
			int offset,
			int limit
	) {
		int safeOffset = Math.max(offset, 0);
		int safeLimit = Math.min(Math.max(limit, 1), 100);

		AppLogger.info(
				ProductService.class,
				"Listing products branchId={} name={} offset={} limit={}",
				branchId,
				name,
				safeOffset,
				safeLimit);

		return branchRepository.findById(branchId)
				.switchIfEmpty(Mono.defer(() -> {
					AppLogger.warn(ProductService.class, "Branch not found id={}", branchId);
					return Mono.error(new ResourceNotFoundException("Branch not found with id: " + branchId));
				}))
				.flatMap(branch -> Mono.zip(
						productRepository.listByBranchId(branch.getId(), name, safeOffset, safeLimit).collectList(),
						productRepository.countByBranchId(branch.getId(), name)
				))
				.map(tuple -> {
					List<ProductResponse> items = tuple.getT1().stream()
							.map(ProductResponse::from)
							.toList();
					long total = tuple.getT2();
					return PageResponse.of(items, safeOffset, safeLimit, total);
				});
	}
}
