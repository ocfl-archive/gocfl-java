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
package org.objectspace.gocfl.extensions.timestamp;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Configuration for OCFL Community Extension {@code NNNN-timestamp}.
 *
 * @author Juergen Enge
 */
public class TimestampConfig implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonProperty("extensionName")
    private String extensionName = TimestampExtension.NAME;

    @JsonProperty("storageType")
    private String storageType = "area";

    @JsonProperty("storageName")
    private String storageName = "timestamp";

    @JsonProperty("tsa")
    private String tsa = "";

    @JsonProperty("digest")
    private String digest = "sha512";

    public TimestampConfig() {
    }

    public TimestampConfig(String storageType, String storageName, String tsa, String digest) {
        this.storageType = storageType != null ? storageType : "area";
        this.storageName = storageName != null ? storageName : "timestamp";
        this.tsa = tsa != null ? tsa : "";
        this.digest = digest != null ? digest : "sha512";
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
        this.storageName = storageName != null ? storageName : "timestamp";
    }

    public String getTsa() {
        return tsa;
    }

    public void setTsa(String tsa) {
        this.tsa = tsa != null ? tsa : "";
    }

    public String getDigest() {
        return digest;
    }

    public void setDigest(String digest) {
        this.digest = digest != null ? digest : "sha512";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TimestampConfig that = (TimestampConfig) o;
        return Objects.equals(extensionName, that.extensionName) &&
                Objects.equals(storageType, that.storageType) &&
                Objects.equals(storageName, that.storageName) &&
                Objects.equals(tsa, that.tsa) &&
                Objects.equals(digest, that.digest);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extensionName, storageType, storageName, tsa, digest);
    }

    @Override
    public String toString() {
        return "TimestampConfig{" +
                "extensionName='" + extensionName + '\'' +
                ", storageType='" + storageType + '\'' +
                ", storageName='" + storageName + '\'' +
                ", tsa='" + tsa + '\'' +
                ", digest='" + digest + '\'' +
                '}';
    }
}
