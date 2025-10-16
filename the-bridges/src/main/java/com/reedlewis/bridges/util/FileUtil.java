package com.reedlewis.bridges.util;

import java.io.IOException;
import java.nio.file.*;

public final class FileUtil {
    private FileUtil() {}

    /** Recursively copy a folder (overwrites existing files). */
    public static void copyFolder(Path source, Path target) throws IOException {
        if (!Files.exists(source)) throw new IOException("Source not found: " + source);
        Files.createDirectories(target);
        try (var stream = Files.walk(source)) {
            stream.forEach(srcPath -> {
                try {
                    Path rel = source.relativize(srcPath);
                    Path dstPath = target.resolve(rel);
                    if (Files.isDirectory(srcPath)) {
                        Files.createDirectories(dstPath);
                    } else {
                        Files.createDirectories(dstPath.getParent());
                        Files.copy(srcPath, dstPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
        }
    }
}
