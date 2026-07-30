package com.windchill.wcadmin.profile;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

class ProfileFormTemplateTest {
    private static final Pattern OPTION_WITHOUT_VALUE =
        Pattern.compile("<option(?![^>]*\\b(?:value|th:value)=)[^>]*>", Pattern.CASE_INSENSITIVE);

    @Test
    void everyOptionBoundByThymeleafHasAValue() throws IOException {
        try (var template = getClass().getResourceAsStream("/templates/profiles/form.html")) {
            assertNotNull(template, "Profile form template should be available on the classpath");
            String html = new String(template.readAllBytes(), StandardCharsets.UTF_8);
            assertFalse(OPTION_WITHOUT_VALUE.matcher(html).find(),
                "Every option in a th:field select must declare value or th:value");
        }
    }

    @Test
    void everyEditableFieldHasAnInlineErrorTarget() throws IOException {
        try (var template = getClass().getResourceAsStream("/templates/profiles/form.html")) {
            assertNotNull(template, "Profile form template should be available on the classpath");
            String html = new String(template.readAllBytes(), StandardCharsets.UTF_8);
            for (String field : List.of("profileId", "displayName", "windchillVersion",
                     "artifactVersion", "osMajor", "minimumMinorVersion", "cpus", "memoryMb",
                     "diskGb", "javaMajor", "sqlMajor", "maxMemoryMb")) {
                assertTrue(html.contains("th:errors=\"*{" + field + "}\""),
                    () -> "Missing inline error output for " + field);
            }
        }
    }
}
