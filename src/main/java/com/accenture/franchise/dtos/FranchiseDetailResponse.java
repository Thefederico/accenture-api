package com.accenture.franchise.dtos;

import java.time.Instant;

import com.accenture.franchise.modelos.Franchise;

public record FranchiseDetailResponse(
		Long id,
		String name,
		long branchCount,
		Instant createdAt,
		Instant updatedAt
) {

	public static FranchiseDetailResponse from(Franchise franchise, long branchCount) {
		return new FranchiseDetailResponse(
				franchise.getId(),
				franchise.getName(),
				branchCount,
				franchise.getCreatedAt(),
				franchise.getUpdatedAt()
		);
	}
}
