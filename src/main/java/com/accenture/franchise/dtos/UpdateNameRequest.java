package com.accenture.franchise.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateNameRequest(
		@NotBlank(message = "Name is required")
		@Size(min = 1, max = 150, message = "Name must be between 1 and 150 characters")
		String name
) {
}
