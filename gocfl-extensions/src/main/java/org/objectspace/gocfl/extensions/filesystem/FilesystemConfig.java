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

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Configuration for OCFL Community Extension {@code NNNN-filesystem}.
 *
 * @author Juergen Enge
 */
public class FilesystemConfig implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonProperty("extensionName")
    private String extensionName = FilesystemExtension.NAME;

    @JsonProperty("folders")
    private String folders = "";

    @JsonProperty("storageType")
    private String storageType = "";

    @JsonProperty("storageName")
    private String storageName = "";

    @JsonProperty("compress")
    private String compress = "none";

    public FilesystemConfig() {
    }

    public FilesystemConfig(String folders, String storageType, String storageName, String compress) {
        this.folders = folders != null ? folders : "";
        this.storageType = storageType != null ? storageType : "";
        this.storageName = storageName != null ? storageName : "";
        this.compress = compress != null ? compress : "none";
    }

    public String getExtensionName() {
        return extensionName;
    }

    public void setExtensionName(String extensionName) {
        this.extensionName = extensionName;
    }

    public String getFolders() {
        return folders;
    }

    public void setFolders(String folders) {
        this.folders = folders != null ? folders : "";
    }

    public String getStorageType() {
        return storageType;
    }

    public void setStorageType(String storageType) {
        this.storageType = storageType != null ? storageType : "";
    }

    public String getStorageName() {
        return storageName;
    }

    public void setStorageName(String storageName) {
        this.storageName = storageName != null ? storageName : "";
    }

    public String getCompress() {
        return compress;
    }

    public void setCompress(String compress) {
        this.compress = compress != null ? compress : "none";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FilesystemConfig that = (FilesystemConfig) o;
        return Objects.equals(extensionName, that.extensionName) &&
                Objects.equals(folders, that.folders) &&
                Objects.equals(storageType, that.storageType) &&
                Objects.equals(storageName, that.storageName) &&
                Objects.equals(compress, that.compress);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extensionName, folders, storageType, storageName, compress);
    }

    @Override
    public String toString() {
        return "FilesystemConfig{" +
                "extensionName='" + extensionName + '\'' +
                ", folders='" + folders + '\'' +
                ", storageType='" + storageType + '\'' +
                ", storageName='" + storageName + '\'' +
                ", compress='" + compress + '\'' +
                '}';
    }
}
