package com.accenture.franchise.modelos;

import java.time.Instant;
import java.util.Objects;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Table("products")
public class Product {

	@Id
	private Long id;

	@NotNull
	@Column("branch_id")
	private Long branchId;

	@NotBlank
	@Size(max = 150)
	private String name;

	@NotNull
	@Min(0)
	private Integer stock = 0;

	@CreatedDate
	@Column("created_at")
	private Instant createdAt;

	@LastModifiedDate
	@Column("updated_at")
	private Instant updatedAt;

	public Product() {
	}

	public Product(Long branchId, String name, Integer stock) {
		this.branchId = branchId;
		this.name = name;
		this.stock = stock != null ? stock : 0;
	}

	public Product(Long id, Long branchId, String name, Integer stock, Instant createdAt, Instant updatedAt) {
		this.id = id;
		this.branchId = branchId;
		this.name = name;
		this.stock = stock != null ? stock : 0;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getBranchId() {
		return branchId;
	}

	public void setBranchId(Long branchId) {
		this.branchId = branchId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public Integer getStock() {
		return stock;
	}

	public void setStock(Integer stock) {
		this.stock = stock != null ? stock : 0;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof Product other)) {
			return false;
		}
		return id != null && Objects.equals(id, other.id);
	}

	@Override
	public int hashCode() {
		return getClass().hashCode();
	}
}
