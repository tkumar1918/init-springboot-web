package dev.tushar.projectgen.service;

import dev.tushar.projectgen.exception.ProjectGenerationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UnzipServiceTest {

    private final UnzipService unzipService = new UnzipService();

    @TempDir
    Path tempDir;

    @Test
    void extractsFilesAndDirectories() throws IOException {
        byte[] zip = buildZip(
                entry("dir/", new byte[0], true),
                entry("dir/hello.txt", "hello".getBytes(), false),
                entry("root.txt", "root".getBytes(), false)
        );

        Path dest = tempDir.resolve("out");
        unzipService.inMemoryUnzip(zip, dest);

        assertThat(dest.resolve("dir/hello.txt")).content().isEqualTo("hello");
        assertThat(dest.resolve("root.txt")).content().isEqualTo("root");
    }

    @Test
    void preservesBinaryContent() throws IOException {
        byte[] payload = new byte[]{0, 1, 2, 3, 4, 5, 6, 7, (byte) 0xFF};
        byte[] zip = buildZip(entry("bin.dat", payload, false));

        Path dest = tempDir.resolve("out");
        unzipService.inMemoryUnzip(zip, dest);

        assertThat(dest.resolve("bin.dat")).hasBinaryContent(payload);
    }

    @Test
    void rejectsZipSlip() {
        byte[] zip = buildZip(entry("../escaped.txt", "evil".getBytes(), false));

        Path dest = tempDir.resolve("out");

        assertThatThrownBy(() -> unzipService.inMemoryUnzip(zip, dest))
                .isInstanceOf(ProjectGenerationException.class)
                .hasMessageContaining("escapes target directory");

        assertThat(tempDir.resolve("escaped.txt")).doesNotExist();
    }

    @Test
    void ignoresInvalidZipContentGracefully() {
        byte[] notAZip = "not a zip".getBytes();

        Path dest = tempDir.resolve("out");
        // ZipInputStream tolerates non-zip input by yielding no entries; the service
        // should complete without creating files rather than throwing.
        unzipService.inMemoryUnzip(notAZip, dest);

        assertThat(Files.exists(dest)).isFalse();
    }

    private record ZipTestEntry(String name, byte[] content, boolean directory) {
    }

    private static ZipTestEntry entry(String name, byte[] content, boolean directory) {
        return new ZipTestEntry(name, content, directory);
    }

    private static byte[] buildZip(ZipTestEntry... entries) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (ZipTestEntry e : entries) {
                ZipEntry zipEntry = new ZipEntry(e.name());
                // directory entries end with "/" per the zip spec; ZipOutputStream
                // marks them as directories automatically based on the name
                zos.putNextEntry(zipEntry);
                if (!e.directory()) {
                    zos.write(e.content());
                }
                zos.closeEntry();
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to build test zip", e);
        }
        return baos.toByteArray();
    }
}
