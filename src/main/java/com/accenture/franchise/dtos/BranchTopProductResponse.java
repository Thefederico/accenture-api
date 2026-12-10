package com.accenture.franchise.dtos;

public record BranchTopProductResponse(
		Long branchId,
		String branchName,
		Long productId,
		String productName,
		Integer stock
) {
}
