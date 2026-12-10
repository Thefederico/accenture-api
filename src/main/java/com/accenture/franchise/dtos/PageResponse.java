package com.accenture.franchise.dtos;

import java.util.List;

public record PageResponse<T>(
		List<T> items,
		int offset,
		int limit,
		long total,
		boolean hasMore
) {

	public static <T> PageResponse<T> of(List<T> items, int offset, int limit, long total) {
		boolean hasMore = (offset + items.size()) < total;
		return new PageResponse<>(items, offset, limit, total, hasMore);
	}
}
