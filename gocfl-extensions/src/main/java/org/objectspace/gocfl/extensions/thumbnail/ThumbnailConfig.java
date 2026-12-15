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
package org.objectspace.gocfl.extensions.thumbnail;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Configuration for OCFL Community Extension {@code NNNN-thumbnail}.
 *
 * @author Juergen Enge
 */
public class ThumbnailConfig implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonProperty("extensionName")
    private String extensionName = ThumbnailExtension.NAME;

    @JsonProperty("compress")
    private String compress = "gzip";

    @JsonProperty("storageType")
    private String storageType = "extension";

    @JsonProperty("storageName")
    private String storageName = "data";

    @JsonProperty("ext")
    private String ext = "png";

    @JsonProperty("width")
    private int width = 256;

    @JsonProperty("height")
    private int height = 256;

    @JsonProperty("singleDirectory")
    private boolean singleDirectory = false;

    public ThumbnailConfig() {
    }

    public ThumbnailConfig(String storageType, String storageName, String ext, int width, int height) {
        this.storageType = storageType != null ? storageType : "extension";
        this.storageName = storageName != null ? storageName : "data";
        this.ext = ext != null ? ext : "png";
        this.width = width > 0 ? width : 256;
        this.height = height > 0 ? height : 256;
    }

    public String getExtensionName() {
        return extensionName;
    }

    public void setExtensionName(String extensionName) {
        this.extensionName = extensionName;
    }

    public String getCompress() {
        return compress;
    }

    public void setCompress(String compress) {
        this.compress = compress != null ? compress : "none";
    }

    public String getStorageType() {
        return storageType;
    }

    public void setStorageType(String storageType) {
        this.storageType = storageType != null ? storageType : "extension";
    }

    public String getStorageName() {
        return storageName;
    }

    public void setStorageName(String storageName) {
        this.storageName = storageName != null ? storageName : "data";
    }

    public String getExt() {
        return ext;
    }

    public void setExt(String ext) {
        this.ext = ext != null ? ext : "png";
    }

    public int getWidth() {
        return width;
    }

    public void setWidth(int width) {
        this.width = width;
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public boolean isSingleDirectory() {
        return singleDirectory;
    }

    public void setSingleDirectory(boolean singleDirectory) {
        this.singleDirectory = singleDirectory;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ThumbnailConfig that = (ThumbnailConfig) o;
        return width == that.width &&
                height == that.height &&
                singleDirectory == that.singleDirectory &&
                Objects.equals(extensionName, that.extensionName) &&
                Objects.equals(compress, that.compress) &&
                Objects.equals(storageType, that.storageType) &&
                Objects.equals(storageName, that.storageName) &&
                Objects.equals(ext, that.ext);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extensionName, compress, storageType, storageName, ext, width, height, singleDirectory);
    }

    @Override
    public String toString() {
        return "ThumbnailConfig{" +
                "extensionName='" + extensionName + '\'' +
                ", compress='" + compress + '\'' +
                ", storageType='" + storageType + '\'' +
                ", storageName='" + storageName + '\'' +
                ", ext='" + ext + '\'' +
                ", width=" + width +
                ", height=" + height +
                ", singleDirectory=" + singleDirectory +
                '}';
    }
}
