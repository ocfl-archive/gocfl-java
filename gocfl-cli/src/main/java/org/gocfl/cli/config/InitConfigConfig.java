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
 * Configuration options for generating config skeletons ({@code initconfig} command).
 *
 * @author Juergen Enge
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class InitConfigConfig {

    @JsonAlias({"configfolder", "ConfigFolder", "config_folder"})
    private String configFolder = "~/gocfl";

    @JsonAlias({"tomlfile", "TOMLFile", "toml_file"})
    private String tomlFile = "gocfl.toml";

    @JsonAlias({"extensionfolder", "ExtensionFolder", "extension_folder"})
    private String extensionFolder = "extensions";

    @JsonAlias({"scriptfolder", "ScriptFolder", "script_folder"})
    private String scriptFolder = "scripts";

    @JsonAlias({"fullconfig", "FullConfig", "full_config"})
    private boolean fullConfig = false;

    @JsonAlias({"extensions", "Extensions"})
    private boolean extensions = true;

    @JsonAlias({"scripts", "Scripts"})
    private boolean scripts = true;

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
}
