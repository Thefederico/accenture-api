package com.accenture.franchise.config;

import java.lang.reflect.Method;
import java.util.Arrays;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Exige el patrón estilo @Nested @DisplayName en las clases de test que heredan de las plantillas:
 * - @DisplayName en la clase raíz
 * - Todos los @Test dentro de clases @Nested con @DisplayName
 * - @DisplayName en cada método @Test
 */
public class JestStyleExtension implements BeforeAllCallback {

	@Override
	public void beforeAll(ExtensionContext context) {
		Class<?> testClass = context.getRequiredTestClass();
		if (testClass.isAnnotationPresent(Nested.class)) {
			return;
		}
		validateRootClass(testClass);
	}

	private void validateRootClass(Class<?> rootClass) {
		requireDisplayName(rootClass, "la clase de test " + rootClass.getSimpleName());

		boolean hasDirectTests = Arrays.stream(rootClass.getDeclaredMethods())
				.anyMatch(method -> method.isAnnotationPresent(Test.class));
		if (hasDirectTests) {
			throw new IllegalStateException(
					rootClass.getSimpleName() + " debe agrupar los @Test dentro de clases @Nested + @DisplayName");
		}

		Class<?>[] nestedClasses = Arrays.stream(rootClass.getDeclaredClasses())
				.filter(nested -> nested.isAnnotationPresent(Nested.class))
				.toArray(Class<?>[]::new);

		if (nestedClasses.length == 0) {
			throw new IllegalStateException(
					rootClass.getSimpleName() + " debe declarar al menos una clase interna @Nested + @DisplayName");
		}

		for (Class<?> nested : nestedClasses) {
			validateNestedClass(nested);
		}
	}

	private void validateNestedClass(Class<?> nestedClass) {
		requireDisplayName(nestedClass, "la clase @Nested " + nestedClass.getSimpleName());

		for (Method method : nestedClass.getDeclaredMethods()) {
			if (method.isAnnotationPresent(Test.class)) {
				requireDisplayName(method, "el método @Test " + nestedClass.getSimpleName() + "." + method.getName());
			}
		}

		for (Class<?> inner : nestedClass.getDeclaredClasses()) {
			if (inner.isAnnotationPresent(Nested.class)) {
				validateNestedClass(inner);
			}
		}
	}

	private void requireDisplayName(java.lang.reflect.AnnotatedElement element, String target) {
		DisplayName displayName = element.getAnnotation(DisplayName.class);
		if (displayName == null || displayName.value().isBlank()) {
			throw new IllegalStateException("Falta @DisplayName(\"...\") en " + target);
		}
	}
}
