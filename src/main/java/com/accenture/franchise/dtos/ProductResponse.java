package com.accenture.franchise.dtos;

import java.time.Instant;

import com.accenture.franchise.modelos.Product;

public record ProductResponse(
		Long id,
		Long branchId,
		String name,
		Integer stock,
		Instant createdAt,
		Instant updatedAt
) {

	public static ProductResponse from(Product product) {
		return new ProductResponse(
				product.getId(),
				product.getBranchId(),
				product.getName(),
				product.getStock(),
				product.getCreatedAt(),
				product.getUpdatedAt()
		);
	}
}
