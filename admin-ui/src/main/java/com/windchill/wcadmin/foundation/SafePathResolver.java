package com.windchill.wcadmin.foundation;

import java.io.IOException;
import java.nio.file.*;

import org.springframework.stereotype.Component;

@Component
public class SafePathResolver {
    public Path resolve(Path root, String relative) throws IOException {
        if (relative == null || relative.isBlank())
            throw new IllegalArgumentException("Artifact path is required");
        Path normalized = root.toAbsolutePath().normalize();
        Path requested = Path.of(relative);
        if (requested.isAbsolute())
            throw new IllegalArgumentException("Absolute artifact paths are not accepted");
        Path result = normalized.resolve(requested).normalize();
        if (!result.startsWith(normalized))
            throw new IllegalArgumentException("Unsafe artifact path");
        if (Files.exists(result)) {
            Path realRoot = normalized.toRealPath();
            Path real = result.toRealPath();
            if (!real.startsWith(realRoot))
                throw new IllegalArgumentException("Artifact escapes repository root");
            return real;
        }
        return result;
    }
}
