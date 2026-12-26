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
package org.objectspace.gocfl.cli.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration options for generating config skeletons ({@code initconfig} command).
 *
 * @author Juergen Enge
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class InitConfigConfig {

    @JsonProperty("configfolder")
    private String configFolder = "~/gocfl";

    @JsonProperty("tomlfile")
    private String tomlFile = "gocfl.toml";

    @JsonProperty("extensionfolder")
    private String extensionFolder = "extensions";

    @JsonProperty("scriptfolder")
    private String scriptFolder = "scripts";

    @JsonProperty("fullconfig")
    private boolean fullConfig = false;

    @JsonProperty("extensions")
    private boolean extensions = true;

    @JsonProperty("scripts")
    private boolean scripts = true;

    @JsonProperty("storagerootextensions")
    private List<String> storageRootExtensions = new ArrayList<>();

    @JsonProperty("objectextensions")
    private List<String> objectExtensions = new ArrayList<>();

    public InitConfigConfig() {}

    public String getConfigFolder() {
        return configFolder;
    }

    public void setConfigFolder(String configFolder) {
        this.configFolder = configFolder;
    }

    public String getTomlFile() {
        return tomlFile;
    }

    public void setTomlFile(String tomlFile) {
        this.tomlFile = tomlFile;
    }

    public String getExtensionFolder() {
        return extensionFolder;
    }

    public void setExtensionFolder(String extensionFolder) {
        this.extensionFolder = extensionFolder;
    }

    public String getScriptFolder() {
        return scriptFolder;
    }

    public void setScriptFolder(String scriptFolder) {
        this.scriptFolder = scriptFolder;
    }

    public boolean isFullConfig() {
        return fullConfig;
    }

    public void setFullConfig(boolean fullConfig) {
        this.fullConfig = fullConfig;
    }

    public boolean isExtensions() {
        return extensions;
    }

    public void setExtensions(boolean extensions) {
        this.extensions = extensions;
    }

    public boolean isScripts() {
        return scripts;
    }

    public void setScripts(boolean scripts) {
        this.scripts = scripts;
    }

    public List<String> getStorageRootExtensions() {
        return storageRootExtensions;
    }

    public void setStorageRootExtensions(List<String> storageRootExtensions) {
        this.storageRootExtensions = storageRootExtensions != null ? new ArrayList<>(storageRootExtensions) : new ArrayList<>();
    }

    public List<String> getObjectExtensions() {
        return objectExtensions;
    }

    public void setObjectExtensions(List<String> objectExtensions) {
        this.objectExtensions = objectExtensions != null ? new ArrayList<>(objectExtensions) : new ArrayList<>();
    }
}
