package com.windchill.wcadmin.profile;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

class ProfileDraftJavaBeanTest {
    @Test
    void exposesEveryTemplateFieldAsReadableAndWritableJavaBeanProperty() throws Exception {
        Map<String, PropertyDescriptor> properties =
            java.util.Arrays
                .stream(Introspector.getBeanInfo(ProfileDraft.class).getPropertyDescriptors())
                .collect(Collectors.toMap(PropertyDescriptor::getName, Function.identity()));

        for (String propertyName : new String[] {"profileId", "displayName", "windchillVersion",
                 "artifactVersion", "cpus", "memoryMb", "diskGb", "osMajor", "minimumMinorVersion",
                 "javaMajor", "sqlMajor", "maxMemoryMb"}) {
            PropertyDescriptor property = properties.get(propertyName);
            assertNotNull(property, () -> "Missing JavaBean property: " + propertyName);
            assertNotNull(property.getReadMethod(), () -> "Missing getter for: " + propertyName);
            assertNotNull(property.getWriteMethod(), () -> "Missing setter for: " + propertyName);
        }
    }
}
