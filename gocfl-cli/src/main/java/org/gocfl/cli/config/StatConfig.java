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
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration options for the {@code stat} command.
 *
 * @author Juergen Enge
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class StatConfig {

    @JsonAlias({"info", "Info"})
    @JsonDeserialize(using = StringListDeserializer.class)
    private List<String> info = new ArrayList<>(List.of(
            "ExtensionConfigs",
            "Objects",
            "ObjectVersionState",
            "ObjectManifest",
            "ObjectFolders",
            "Extension",
            "ObjectVersions",
            "ObjectExtension",
            "ObjectExtensionConfigs"
    ));

    @JsonAlias({"objectpath", "ObjectPath", "object_path"})
    private String objectPath = "";

    @JsonAlias({"objectid", "ObjectID", "object_id", "ObjectId"})
    private String objectId = "";

    public StatConfig() {}

    public List<String> getInfo() {
        return info;
    }

    public void setInfo(List<String> info) {
        this.info = info;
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
}
