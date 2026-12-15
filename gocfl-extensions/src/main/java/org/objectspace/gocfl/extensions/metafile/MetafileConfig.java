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
package org.objectspace.gocfl.extensions.metafile;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Configuration for OCFL Community Extension {@code NNNN-metafile}.
 *
 * @author Juergen Enge
 */
public class MetafileConfig implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonProperty("extensionName")
    private String extensionName = MetafileExtension.NAME;

    @JsonProperty("storageType")
    private String storageType = "";

    @JsonProperty("storageName")
    private String storageName = "";

    @JsonProperty("name")
    private String name = "";

    @JsonProperty("schema")
    private String schema = "";

    @JsonProperty("schemaUrl")
    private String schemaUrl = "";

    public MetafileConfig() {
    }

    public MetafileConfig(String storageType, String storageName, String name, String schema, String schemaUrl) {
        this.storageType = storageType != null ? storageType : "";
        this.storageName = storageName != null ? storageName : "";
        this.name = name != null ? name : "";
        this.schema = schema != null ? schema : "";
        this.schemaUrl = schemaUrl != null ? schemaUrl : "";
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
        this.storageType = storageType != null ? storageType : "";
    }

    public String getStorageName() {
        return storageName;
    }

    public void setStorageName(String storageName) {
        this.storageName = storageName != null ? storageName : "";
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name != null ? name : "";
    }

    public String getSchema() {
        return schema;
    }

    public void setSchema(String schema) {
        this.schema = schema != null ? schema : "";
    }

    public String getSchemaUrl() {
        return schemaUrl;
    }

    public void setSchemaUrl(String schemaUrl) {
        this.schemaUrl = schemaUrl != null ? schemaUrl : "";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MetafileConfig that = (MetafileConfig) o;
        return Objects.equals(extensionName, that.extensionName) &&
                Objects.equals(storageType, that.storageType) &&
                Objects.equals(storageName, that.storageName) &&
                Objects.equals(name, that.name) &&
                Objects.equals(schema, that.schema) &&
                Objects.equals(schemaUrl, that.schemaUrl);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extensionName, storageType, storageName, name, schema, schemaUrl);
    }

    @Override
    public String toString() {
        return "MetafileConfig{" +
                "extensionName='" + extensionName + '\'' +
                ", storageType='" + storageType + '\'' +
                ", storageName='" + storageName + '\'' +
                ", name='" + name + '\'' +
                ", schema='" + schema + '\'' +
                ", schemaUrl='" + schemaUrl + '\'' +
                '}';
    }
}
