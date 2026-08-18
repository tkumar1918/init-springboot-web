package dev.tushar.projectgen.service;

import dev.tushar.projectgen.exception.ProjectGenerationException;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
public class UnzipService {

    public void inMemoryUnzip(byte[] zipContent, Path destDir) {
        Path normalizedDest = destDir.toAbsolutePath().normalize();
        try (var zis = new ZipInputStream(new ByteArrayInputStream(zipContent))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                Path path = normalizedDest.resolve(entry.getName()).normalize();
                if (!path.startsWith(normalizedDest)) {
                    throw new ProjectGenerationException("Zip entry escapes target directory: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(path);
                } else {
                    if (path.getParent() != null) {
                        Files.createDirectories(path.getParent());
                    }
                    try (var out = Files.newOutputStream(path, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
                        zis.transferTo(out);
                    }
                }
                zis.closeEntry();
            }
        } catch (IOException ex) {
            throw new ProjectGenerationException("Failed to unzip project (in-memory)", ex);
        }
    }

}