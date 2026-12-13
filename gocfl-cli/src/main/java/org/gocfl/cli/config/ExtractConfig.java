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
package org.gocfl.cli.config;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Configuration options for the {@code extract} command.
 *
 * @author Juergen Enge
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ExtractConfig {

    @JsonAlias({"manifest", "Manifest"})
    private boolean manifest = false;

    @JsonAlias({"version", "Version"})
    private String version = "latest";

    @JsonAlias({"objectpath", "ObjectPath", "object_path"})
    private String objectPath = "";

    @JsonAlias({"objectid", "ObjectID", "object_id", "ObjectId"})
    private String objectId = "";

    @JsonAlias({"area", "Area"})
    private String area = "";

    public ExtractConfig() {}

    public boolean isManifest() {
        return manifest;
    }

    public void setManifest(boolean manifest) {
        this.manifest = manifest;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getObjectPath() {
        return objectPath;
    }

    public void setObjectPath(String objectPath) {
        this.objectPath = objectPath;
    }

    public String getObjectId() {
        return objectId;
    }

    public void setObjectId(String objectId) {
        this.objectId = objectId;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }
}
