package com.jiyu.media.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

/**
 * 媒体物理存储抽象。
 */
public interface MediaStorage {
    Path createTemp() throws IOException;

    void save(Path temp, String storageKey, String contentType) throws IOException;


    void delete(String storageKey) throws IOException;

    boolean exists(String storageKey);

    InputStream open(String storageKey, long offset, long length) throws IOException;

    long size(String storageKey) throws IOException;
}
