package com.accenture.franchise.dtos;

import java.time.Instant;

import com.accenture.franchise.modelos.Branch;

public record BranchResponse(
		Long id,
		Long franchiseId,
		String name,
		Instant createdAt,
		Instant updatedAt
) {

	public static BranchResponse from(Branch branch) {
		return new BranchResponse(
				branch.getId(),
				branch.getFranchiseId(),
				branch.getName(),
				branch.getCreatedAt(),
				branch.getUpdatedAt()
		);
	}
}
