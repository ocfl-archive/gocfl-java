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
package org.objectspace.gocfl.extensions.filesystem;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

/**
 * Line entry for the filesystem metadata JSONL stream.
 *
 * @author Juergen Enge
 */
public class FilesystemLine {

    @JsonProperty("path")
    private String path;

    @JsonProperty("meta")
    private FilesystemMeta meta;

    public FilesystemLine() {
    }

    public FilesystemLine(String path, FilesystemMeta meta) {
        this.path = path;
        this.meta = meta;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public FilesystemMeta getMeta() {
        return meta;
    }

    public void setMeta(FilesystemMeta meta) {
        this.meta = meta;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FilesystemLine that = (FilesystemLine) o;
        return Objects.equals(path, that.path) &&
                Objects.equals(meta, that.meta);
    }

    @Override
    public int hashCode() {
        return Objects.hash(path, meta);
    }

    @Override
    public String toString() {
        return "FilesystemLine{" +
                "path='" + path + '\'' +
                ", meta=" + meta +
                '}';
    }
}
