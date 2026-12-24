/*
 * Copyright 2026 University Library Basel
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.objectspace.gocfl.ocfl.object.impl;

import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.object.VersionFsMap;

import java.io.IOException;

/**
 * Standard implementation of {@link VersionFsMap} for resolving version directory virtual filesystems.
 */
public class DefaultVersionFsMap implements VersionFsMap {

    protected ReadOnlyFileSystem baseFS;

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
    public DefaultVersionFsMap(ReadOnlyFileSystem baseFS) {
        this.baseFS = baseFS;
    }

    @Override
    public VersionFsMap withBaseFS(ReadOnlyFileSystem baseFS) {
        this.baseFS = baseFS;
        return this;
    }

    @Override
    public ReadOnlyFileSystem getVersionFS(String version) throws IOException {
        if (baseFS == null) {
            throw new IllegalStateException("Base filesystem is null in VersionFsMap");
        }
        return FileSystemUtils.subRead(baseFS, version);
    }

    @Override
    public void close() throws IOException {
        // No-op
    }
}
