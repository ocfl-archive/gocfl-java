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
package org.objectspace.gocfl.extensions.indexer;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.objectspace.gocfl.ocfl.extension.config.BaseExtensionConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Configuration for OCFL Community Extension {@code NNNN-indexer}.
 *
 * @author Juergen Enge
 */
public class IndexerConfig extends BaseExtensionConfig {

    public static final String DEFAULT_STORAGE_TYPE = "extension";
    public static final String DEFAULT_STORAGE_NAME = "metadata";
    public static final String DEFAULT_COMPRESS = "none";

    @JsonProperty("storageType")
    private String storageType = DEFAULT_STORAGE_TYPE;

    @JsonProperty("storageName")
    private String storageName = DEFAULT_STORAGE_NAME;

    @JsonProperty("actions")
    private List<String> actions = new ArrayList<>();

    @JsonProperty("compress")
    private String compress = DEFAULT_COMPRESS;

    /**
     * Default constructor.
     */
    public IndexerConfig() {
        setExtensionName(IndexerExtension.NAME);
    }

    /**
     * Constructor with storage and actions settings.
     *
     * @param storageType storage type ("extension" or "area")
     * @param storageName folder name inside extension or area
     * @param actions     list of indexer actions to execute
     * @param compress    compression algorithm ("none", "gzip", "brotli")
     */
    public IndexerConfig(String storageType, String storageName, List<String> actions, String compress) {
        this();
        this.storageType = storageType != null ? storageType : DEFAULT_STORAGE_TYPE;
        this.storageName = storageName != null ? storageName : DEFAULT_STORAGE_NAME;
        this.actions = actions != null ? new ArrayList<>(actions) : new ArrayList<>();
        this.compress = compress != null ? compress : DEFAULT_COMPRESS;
    }

    public String getStorageType() {
        return storageType;
    }

    public void setStorageType(String storageType) {
        this.storageType = storageType != null ? storageType : DEFAULT_STORAGE_TYPE;
    }

    public String getStorageName() {
        return storageName;
    }

    public void setStorageName(String storageName) {
        this.storageName = storageName != null ? storageName : DEFAULT_STORAGE_NAME;
    }

    public List<String> getActions() {
        return actions;
    }

    public void setActions(List<String> actions) {
        this.actions = actions != null ? new ArrayList<>(actions) : new ArrayList<>();
    }

    public String getCompress() {
        return compress;
    }

    public void setCompress(String compress) {
        this.compress = compress != null ? compress : DEFAULT_COMPRESS;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        IndexerConfig that = (IndexerConfig) o;
        return Objects.equals(storageType, that.storageType) &&
                Objects.equals(storageName, that.storageName) &&
                Objects.equals(actions, that.actions) &&
                Objects.equals(compress, that.compress);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), storageType, storageName, actions, compress);
    }

    @Override
    public String toString() {
        return "IndexerConfig{" +
                "storageType='" + storageType + '\'' +
                ", storageName='" + storageName + '\'' +
                ", actions=" + actions +
                ", compress='" + compress + '\'' +
                '}';
    }
}
