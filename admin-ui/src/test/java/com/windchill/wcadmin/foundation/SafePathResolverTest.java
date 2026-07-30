package com.windchill.wcadmin.foundation;

import java.nio.file.*;

import org.junit.jupiter.api.*;

class SafePathResolverTest {
    @TempDir Path root;
    SafePathResolver resolver = new SafePathResolver();

    @Test
    void resolvesChild() throws Exception {
        assertTrue(resolver.resolve(root, "group/file.json").startsWith(root));
    }

    @Test
    void rejectsTraversal() {
        assertThrows(
            IllegalArgumentException.class, () -> resolver.resolve(root, "../secret.json"));
    }

    @Test
    void rejectsAbsolute() {
        assertThrows(IllegalArgumentException.class,
            () -> resolver.resolve(root, root.resolve("x").toString()));
    }
}
