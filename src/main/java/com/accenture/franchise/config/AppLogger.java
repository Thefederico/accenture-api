package com.accenture.franchise.config;

import org.slf4j.LoggerFactory;

public final class AppLogger {

	private AppLogger() {
	}

	public static void info(Class<?> source, String message, Object... args) {
		LoggerFactory.getLogger(source).info(message, args);
	}

	public static void warn(Class<?> source, String message, Object... args) {
		LoggerFactory.getLogger(source).warn(message, args);
	}

	public static void debug(Class<?> source, String message, Object... args) {
		LoggerFactory.getLogger(source).debug(message, args);
	}

	public static void error(Class<?> source, String message, Throwable error) {
		LoggerFactory.getLogger(source).error(message, error);
	}
}
