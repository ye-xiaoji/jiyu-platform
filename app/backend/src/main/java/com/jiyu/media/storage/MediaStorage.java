package com.jiyu.media.storage;

import java.io.IOException;
import java.nio.file.Path;

/**
 * 媒体物理存储抽象。
 */
public interface MediaStorage {
    Path createTemp() throws IOException;

    void save(Path temp, String storageKey) throws IOException;


    void delete(String storageKey) throws IOException;

    boolean exists(String storageKey);

    Path resolve(String storageKey) throws IOException;
}
