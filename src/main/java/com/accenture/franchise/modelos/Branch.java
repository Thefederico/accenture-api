package com.accenture.franchise.modelos;

import java.time.Instant;
import java.util.Objects;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Table("branches")
public class Branch {

	@Id
	private Long id;

	@NotNull
	@Column("franchise_id")
	private Long franchiseId;

	@NotBlank
	@Size(max = 150)
	private String name;

	@CreatedDate
	@Column("created_at")
	private Instant createdAt;

	@LastModifiedDate
	@Column("updated_at")
	private Instant updatedAt;

	public Branch() {
	}

	public Branch(Long franchiseId, String name) {
		this.franchiseId = franchiseId;
		this.name = name;
	}

	public Branch(Long id, Long franchiseId, String name, Instant createdAt, Instant updatedAt) {
		this.id = id;
		this.franchiseId = franchiseId;
		this.name = name;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getFranchiseId() {
		return franchiseId;
	}

	public void setFranchiseId(Long franchiseId) {
		this.franchiseId = franchiseId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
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
		if (!(o instanceof Branch other)) {
			return false;
		}
		return id != null && Objects.equals(id, other.id);
	}

	@Override
	public int hashCode() {
		return getClass().hashCode();
	}
}
