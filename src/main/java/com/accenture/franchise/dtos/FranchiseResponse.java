package com.accenture.franchise.dtos;

import java.time.Instant;

import com.accenture.franchise.modelos.Franchise;

public record FranchiseResponse(
		Long id,
		String name,
		Instant createdAt,
		Instant updatedAt
) {

	public static FranchiseResponse from(Franchise franchise) {
		return new FranchiseResponse(
				franchise.getId(),
				franchise.getName(),
				franchise.getCreatedAt(),
				franchise.getUpdatedAt()
		);
	}
}
