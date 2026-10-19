package com.jiyu.media.infrastructure.storage;

import com.jiyu.media.infrastructure.MediaProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * 本地文件系统媒体存储。
 */
@Component
public class LocalMediaStorage implements MediaStorage {
    private final Path root;

    public LocalMediaStorage(MediaProperties properties) throws IOException {
        root = Path.of(properties.getRoot()).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    @Override
    public Path createTemp() throws IOException {
        return Files.createTempFile(root, ".upload-", ".tmp");
    }

    @Override
    public void save(Path temp, String storageKey) throws IOException {
        Path target = safePath(storageKey);
        Files.createDirectories(target.getParent());
        if (!target.getParent().toRealPath().startsWith(root.toRealPath())) {
            throw new IOException("媒体路径越界");
        }
        try {
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException ex) {
            Files.move(temp, target);
        }
    }

    @Override
    public Resource read(String storageKey) throws IOException {
        Path file = safePath(storageKey);
        if (!Files.isRegularFile(file)) {
            throw new IOException("媒体文件不存在");
        }
        Path realRoot = root.toRealPath();
        if (!file.toRealPath().startsWith(realRoot)) {
            throw new IOException("媒体路径越界");
        }
        return new FileSystemResource(file);
    }

    @Override
    public void delete(String storageKey) throws IOException {
        Files.deleteIfExists(safePath(storageKey));
    }

    @Override
    public boolean exists(String storageKey) {
        try {
            return Files.isRegularFile(safePath(storageKey));
        } catch (IOException ex) {
            return false;
        }
    }

    @Override
    public Path resolve(String storageKey) throws IOException {
        return safePath(storageKey);
    }

    private Path safePath(String storageKey) throws IOException {
        try {
            Path candidate = root.resolve(storageKey).normalize();
            if (!candidate.startsWith(root)) {
                throw new IOException("媒体路径越界");
            }
            return candidate;
        } catch (InvalidPathException ex) {
            throw new IOException("媒体路径无效", ex);
        }
    }
}
