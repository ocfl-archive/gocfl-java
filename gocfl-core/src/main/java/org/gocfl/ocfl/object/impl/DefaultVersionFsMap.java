package org.gocfl.ocfl.object.impl;

import org.gocfl.ocfl.extension.io.ExtensionFileSystem;
import org.gocfl.ocfl.object.VersionFsMap;

import java.io.IOException;

/**
 * Standard implementation of {@link VersionFsMap} for resolving version directory virtual filesystems.
 */
public class DefaultVersionFsMap implements VersionFsMap {

    protected ExtensionFileSystem baseFS;

    /**
     * Constructs a new unattached {@code DefaultVersionFsMap}.
     */
    public DefaultVersionFsMap() {
    }

    /**
     * Constructs a new {@code DefaultVersionFsMap} with the given base filesystem.
     *
     * @param baseFS base virtual filesystem of the object root
     */
    public DefaultVersionFsMap(ExtensionFileSystem baseFS) {
        this.baseFS = baseFS;
    }

    @Override
    public VersionFsMap withBaseFS(ExtensionFileSystem baseFS) {
        this.baseFS = baseFS;
        return this;
    }

    @Override
    public ExtensionFileSystem getVersionFS(String version) throws IOException {
        if (baseFS == null) {
            throw new IllegalStateException("Base filesystem is null in VersionFsMap");
        }
        return baseFS.subFileSystem(version);
    }

    @Override
    public void close() throws IOException {
        // No-op
    }
}
