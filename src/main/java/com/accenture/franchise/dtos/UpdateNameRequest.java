package com.accenture.franchise.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateNameRequest(
		@NotBlank(message = "Name is required")
		@Size(max = 150, message = "Name must not exceed 150 characters")
		String name
) {
}
