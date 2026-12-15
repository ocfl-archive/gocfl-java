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
package org.objectspace.gocfl.extensions.mets;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Configuration for OCFL Community Extension {@code NNNN-mets}.
 *
 * @author Juergen Enge
 */
public class MetsConfig implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonProperty("extensionName")
    private String extensionName = MetsExtension.NAME;

    @JsonProperty("storageType")
    private String storageType = "area";

    @JsonProperty("storageName")
    private String storageName = "metadata";

    @JsonProperty("primaryDescriptiveMetadata")
    private String primaryDescriptiveMetadata = "metadata:info.json";

    @JsonProperty("metsFile")
    private String metsFile = "mets.xml";

    @JsonProperty("premisFile")
    private String premisFile = "premis.xml";

    public MetsConfig() {
    }

    public MetsConfig(String storageType, String storageName, String primaryDescriptiveMetadata, String metsFile, String premisFile) {
        this.storageType = storageType != null ? storageType : "area";
        this.storageName = storageName != null ? storageName : "metadata";
        this.primaryDescriptiveMetadata = primaryDescriptiveMetadata != null ? primaryDescriptiveMetadata : "metadata:info.json";
        this.metsFile = metsFile != null ? metsFile : "mets.xml";
        this.premisFile = premisFile != null ? premisFile : "premis.xml";
    }

    public String getExtensionName() {
        return extensionName;
    }

    public void setExtensionName(String extensionName) {
        this.extensionName = extensionName;
    }

    public String getStorageType() {
        return storageType;
    }

    public void setStorageType(String storageType) {
        this.storageType = storageType != null ? storageType : "area";
    }

    public String getStorageName() {
        return storageName;
    }

    public void setStorageName(String storageName) {
        this.storageName = storageName != null ? storageName : "metadata";
    }

    public String getPrimaryDescriptiveMetadata() {
        return primaryDescriptiveMetadata;
    }

    public void setPrimaryDescriptiveMetadata(String primaryDescriptiveMetadata) {
        this.primaryDescriptiveMetadata = primaryDescriptiveMetadata != null ? primaryDescriptiveMetadata : "";
    }

    public String getMetsFile() {
        return metsFile;
    }

    public void setMetsFile(String metsFile) {
        this.metsFile = metsFile != null ? metsFile : "mets.xml";
    }

    public String getPremisFile() {
        return premisFile;
    }

    public void setPremisFile(String premisFile) {
        this.premisFile = premisFile != null ? premisFile : "premis.xml";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MetsConfig that = (MetsConfig) o;
        return Objects.equals(extensionName, that.extensionName) &&
                Objects.equals(storageType, that.storageType) &&
                Objects.equals(storageName, that.storageName) &&
                Objects.equals(primaryDescriptiveMetadata, that.primaryDescriptiveMetadata) &&
                Objects.equals(metsFile, that.metsFile) &&
                Objects.equals(premisFile, that.premisFile);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extensionName, storageType, storageName, primaryDescriptiveMetadata, metsFile, premisFile);
    }

    @Override
    public String toString() {
        return "MetsConfig{" +
                "extensionName='" + extensionName + '\'' +
                ", storageType='" + storageType + '\'' +
                ", storageName='" + storageName + '\'' +
                ", primaryDescriptiveMetadata='" + primaryDescriptiveMetadata + '\'' +
                ", metsFile='" + metsFile + '\'' +
                ", premisFile='" + premisFile + '\'' +
                '}';
    }
}
