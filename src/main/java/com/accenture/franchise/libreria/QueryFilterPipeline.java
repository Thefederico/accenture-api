package com.accenture.franchise.libreria;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.r2dbc.core.DatabaseClient;

public class QueryFilterPipeline {

	private static final int MIN_LIMIT = 1;
	private static final int MAX_LIMIT = 100;

	private final String baseSql;
	private final List<String> conditions = new ArrayList<>();
	private final Map<String, Object> params = new LinkedHashMap<>();
	private String orderBy;
	private Integer offset;
	private Integer limit;

	private QueryFilterPipeline(String baseSql) {
		if (baseSql == null || baseSql.isBlank()) {
			throw new IllegalArgumentException("baseSql must not be blank");
		}
		this.baseSql = baseSql.trim();
	}

	public static QueryFilterPipeline from(String baseSql) {
		return new QueryFilterPipeline(baseSql);
	}

	public QueryFilterPipeline byId(String column, Long id) {
		String safeColumn = cleanColumn(column);
		if (id != null) {
			String param = safeColumn.replace('.', '_');
			conditions.add(safeColumn + " = :" + param);
			params.put(param, id);
		}
		return this;
	}

	public QueryFilterPipeline byName(String name) {
		if (name != null && !name.isBlank()) {
			conditions.add("LOWER(name) LIKE LOWER(:name)");
			params.put("name", "%" + name.trim() + "%");
		}
		return this;
	}

	public QueryFilterPipeline paginate(String orderByClause, Integer offset, Integer limit) {
		if (orderByClause != null && !orderByClause.isBlank()) {
			String clean = orderByClause.trim();
			for (int i = 0; i < clean.length(); i++) {
				char c = clean.charAt(i);
				if (!Character.isLetterOrDigit(c) && c != '_' && c != '.' && c != ',' && c != ' ') {
					throw new IllegalArgumentException("Invalid ORDER BY clause: " + orderByClause);
				}
			}
			this.orderBy = clean;
		}
		if (offset != null) {
			this.offset = Math.max(offset, 0);
		}
		if (limit != null) {
			this.limit = Math.min(Math.max(limit, MIN_LIMIT), MAX_LIMIT);
		}
		return this;
	}

	public QueryResult build() {
		StringBuilder sql = new StringBuilder(baseSql);
		Map<String, Object> finalParams = new LinkedHashMap<>(params);

		if (!conditions.isEmpty()) {
			boolean hasWhere = baseSql.toUpperCase(Locale.ROOT).contains(" WHERE ");
			sql.append(hasWhere ? " AND " : " WHERE ");
			sql.append(String.join(" AND ", conditions));
		}

		if (orderBy != null) {
			sql.append(" ORDER BY ").append(orderBy);
		}
		if (offset != null) {
			sql.append(" OFFSET :offset");
			finalParams.put("offset", offset);
		}
		if (limit != null) {
			sql.append(" LIMIT :limit");
			finalParams.put("limit", limit);
		}

		return new QueryResult(sql.toString(), Map.copyOf(finalParams));
	}

	private static String cleanColumn(String column) {
		if (column == null || column.isBlank()) {
			throw new IllegalArgumentException("Column name must not be blank");
		}
		String clean = column.trim();
		char first = clean.charAt(0);
		if (!Character.isLetter(first) && first != '_') {
			throw new IllegalArgumentException("Invalid SQL column identifier: " + column);
		}
		for (int i = 1; i < clean.length(); i++) {
			char c = clean.charAt(i);
			if (!Character.isLetterOrDigit(c) && c != '_' && c != '.') {
				throw new IllegalArgumentException("Invalid SQL column identifier: " + column);
			}
		}
		return clean;
	}

	public record QueryResult(String sql, Map<String, Object> params) {

		public DatabaseClient.GenericExecuteSpec bindTo(DatabaseClient client) {
			DatabaseClient.GenericExecuteSpec spec = client.sql(sql);
			for (Map.Entry<String, Object> entry : params.entrySet()) {
				spec = spec.bind(entry.getKey(), entry.getValue());
			}
			return spec;
		}
	}
}
