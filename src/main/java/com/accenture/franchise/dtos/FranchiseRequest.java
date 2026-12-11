package com.accenture.franchise.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FranchiseRequest(
		@NotBlank(message = "Franchise name is required")
		@Size(min = 1, max = 150, message = "Franchise name must be between 1 and 150 characters")
		String name
) {
}
