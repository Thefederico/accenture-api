package com.accenture.franchise.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.util.StringUtils;

/**
 * Translates a libpq-style {@code DB_URL} (e.g. {@code postgresql://user:pass@host/db})
 * into Spring Boot's {@code spring.r2dbc.*} properties when {@code spring.r2dbc.url} is unset.
 */
public class PostgresUrlEnvironmentPostProcessor implements EnvironmentPostProcessor {

	private static final String PROPERTY_SOURCE_NAME = "postgresUrlFromDbUrl";

	@Override
	public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
		if (StringUtils.hasText(environment.getProperty("spring.r2dbc.url"))) {
			return;
		}

		String dbUrl = environment.getProperty("DB_URL");
		if (!StringUtils.hasText(dbUrl)) {
			return;
		}

		Map<String, Object> props = new HashMap<>();
		if (dbUrl.startsWith("r2dbc:")) {
			props.put("spring.r2dbc.url", dbUrl);
		} else if (dbUrl.startsWith("postgresql://") || dbUrl.startsWith("postgres://")) {
			URI uri = URI.create(dbUrl);
			String host = uri.getHost();
			int port = uri.getPort() > 0 ? uri.getPort() : 5432;
			String path = uri.getRawPath() != null ? uri.getRawPath() : "";
			String query = buildQuery(uri.getRawQuery(), host);

			StringBuilder r2dbcUrl = new StringBuilder("r2dbc:postgresql://")
					.append(host)
					.append(':')
					.append(port)
					.append(path);
			if (StringUtils.hasText(query)) {
				r2dbcUrl.append('?').append(query);
			}
			props.put("spring.r2dbc.url", r2dbcUrl.toString());

			String userInfo = uri.getRawUserInfo();
			if (StringUtils.hasText(userInfo)) {
				int colonIndex = userInfo.indexOf(':');
				if (colonIndex >= 0) {
					props.put("spring.r2dbc.username", decode(userInfo.substring(0, colonIndex)));
					props.put("spring.r2dbc.password", decode(userInfo.substring(colonIndex + 1)));
				} else {
					props.put("spring.r2dbc.username", decode(userInfo));
				}
			}
		} else {
			return;
		}

		environment.getPropertySources().addLast(new MapPropertySource(PROPERTY_SOURCE_NAME, props));
	}

	private static String buildQuery(String rawQuery, String host) {
		boolean isLocal = "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host);
		boolean hasSslMode = StringUtils.hasText(rawQuery) && rawQuery.contains("sslMode=");
		if (isLocal || hasSslMode) {
			return rawQuery;
		}
		return StringUtils.hasText(rawQuery) ? rawQuery + "&sslMode=require" : "sslMode=require";
	}

	private static String decode(String value) {
		return URLDecoder.decode(value, StandardCharsets.UTF_8);
	}
}
