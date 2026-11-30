package com.jiyu.media.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.jiyu.media.config.MediaProperties;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalMediaStorageTest {
    @TempDir
    Path root;

    @Test
    void savesSizesStreamsAndDeletes() throws IOException {
        LocalMediaStorage storage = storage();
        Path temp = storage.createTemp();
        Files.write(temp, new byte[] { 0, 1, 2, 3, 4, 5 });
        assertThat(storage.exists("2026/11/example.bin")).isFalse();
        storage.save(temp, "2026/11/example.bin", "application/octet-stream");
        assertThat(temp).doesNotExist();
        assertThat(storage.exists("2026/11/example.bin")).isTrue();
        assertThat(storage.size("2026/11/example.bin")).isEqualTo(6);
        try (InputStream input = storage.open("2026/11/example.bin", 2, 2)) {
            assertThat(input.readAllBytes()).containsExactly(2, 3);
            assertThat(input.read(new byte[0])).isZero();
        }
        for (long length : new long[] { 0, -1, 99 }) {
            try (InputStream input = storage.open("2026/11/example.bin", 3, length)) {
                assertThat(input.readAllBytes()).containsExactly(3, 4, 5);
            }
        }
        try (InputStream input = storage.open("2026/11/example.bin", 0, 2)) {
            assertThat(input.skip(99)).isEqualTo(2);
            assertThat(input.read()).isEqualTo(-1);
        }
        storage.delete("2026/11/example.bin");
        storage.delete("2026/11/example.bin");
        assertThat(storage.exists("2026/11/example.bin")).isFalse();
    }

    @Test
    void rejectsEscapingStorageKeysWithoutConsumingTemp() throws IOException {
        LocalMediaStorage storage = storage();
        Path temp = storage.createTemp();
        Files.writeString(temp, "retained");
        String key = "../outside.bin";
        assertThatThrownBy(() -> storage.save(temp, key, "application/octet-stream")).isInstanceOf(IOException.class);
        assertThatThrownBy(() -> storage.open(key, 0, 0)).isInstanceOf(IOException.class);
        assertThatThrownBy(() -> storage.size(key)).isInstanceOf(IOException.class);
        assertThatThrownBy(() -> storage.delete(key)).isInstanceOf(IOException.class);
        assertThat(storage.exists(key)).isFalse();
        assertThat(Files.readString(temp)).isEqualTo("retained");
    }

    private LocalMediaStorage storage() throws IOException {
        MediaProperties properties = new MediaProperties();
        properties.setRoot(root.toString());
        return new LocalMediaStorage(properties);
    }
}
