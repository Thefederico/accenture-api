package com.accenture.franchise.dtos;

import java.time.Instant;

import com.accenture.franchise.modelos.Branch;
import com.fasterxml.jackson.annotation.JsonInclude;

public record BranchDetailResponse(
		Long id,
		Long franchiseId,
		String name,
		Instant createdAt,
		Instant updatedAt,
		@JsonInclude(JsonInclude.Include.NON_NULL)
		FranchiseResponse franchise
) {

	public static BranchDetailResponse from(Branch branch) {
		return new BranchDetailResponse(
				branch.getId(),
				branch.getFranchiseId(),
				branch.getName(),
				branch.getCreatedAt(),
				branch.getUpdatedAt(),
				null
		);
	}
}
