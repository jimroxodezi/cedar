package io.github.jimroxodezi.cedar;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Writes generated files to a project directory.
 *
 * <p>The writer normalises every destination path and rejects any file that
 * would escape the target root, preventing path traversal through generated
 * paths.</p>
 */
public final class ProjectWriter {

    /**
     * Writes all generated files beneath the given root directory.
     *
     * <p>Parent directories are created as needed. Each destination is
     * normalised and checked to ensure it remains inside {@code root}.</p>
     *
     * @param root  the project root directory
     * @param files the files to write, relative to {@code root}
     * @throws IOException if a file cannot be created or written, or if a
     *                     generated path resolves outside the project root
     */
    public void write(Path root, List<GeneratedFile> files) throws IOException {
        Path base = root.toAbsolutePath().normalize();
        for (GeneratedFile f : files) {
            Path target = base.resolve(f.path()).normalize();
            if (!target.startsWith(base)) {
                throw new IOException("Refusing to write outside the project: " + target);
            }
            Files.createDirectories(target.getParent());
            Files.writeString(target, f.content());
        }
    }
}