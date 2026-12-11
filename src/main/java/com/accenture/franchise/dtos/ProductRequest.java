package com.accenture.franchise.dtos;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProductRequest(
		@NotBlank(message = "Product name is required")
		@Size(min = 1, max = 150, message = "Product name must be between 1 and 150 characters")
		String name,
		@NotNull(message = "Stock is required")
		@Min(value = 0, message = "Stock must be greater than or equal to 0")
		Integer stock
) {
}
