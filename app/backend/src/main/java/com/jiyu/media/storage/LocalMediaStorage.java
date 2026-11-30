package com.jiyu.media.storage;

import com.jiyu.media.config.MediaProperties;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/**
 * 本地文件系统媒体存储。
 */
@Component
@ConditionalOnProperty(prefix = "jiyu.media", name = "storage", havingValue = "local", matchIfMissing = true)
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
    public void save(Path temp, String storageKey, String contentType) throws IOException {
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
    public InputStream open(String storageKey, long offset, long length) throws IOException {
        InputStream stream = Files.newInputStream(safePath(storageKey));
        try {
            stream.skipNBytes(offset);
            return length <= 0 ? stream : new BoundedInputStream(stream, length);
        } catch (IOException | RuntimeException ex) {
            stream.close();
            throw ex;
        }
    }

    @Override
    public long size(String storageKey) throws IOException {
        return Files.size(safePath(storageKey));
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

    /** 限制 Range 流的读取与跳过范围，并将关闭操作传递到底层文件流。 */
    private static final class BoundedInputStream extends InputStream {
        private final InputStream delegate;
        private long remaining;

        private BoundedInputStream(InputStream delegate, long remaining) {
            this.delegate = delegate;
            this.remaining = remaining;
        }

        @Override
        public int read() throws IOException {
            if (remaining <= 0)
                return -1;
            int value = delegate.read();
            if (value >= 0)
                remaining--;
            return value;
        }

        @Override
        public int read(byte[] bytes, int offset, int length) throws IOException {
            java.util.Objects.checkFromIndexSize(offset, length, bytes.length);
            if (length == 0)
                return 0;
            if (remaining <= 0)
                return -1;
            int count = delegate.read(bytes, offset, (int) Math.min(length, remaining));
            if (count > 0)
                remaining -= count;
            return count;
        }

        @Override
        public long skip(long count) throws IOException {
            long skipped = delegate.skip(Math.min(Math.max(0, count), remaining));
            remaining -= skipped;
            return skipped;
        }

        @Override
        public void close() throws IOException {
            delegate.close();
        }
    }
}
