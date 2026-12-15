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

/**
 * Configuration options for the {@code init} command.
 *
 * @author Juergen Enge
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class InitConfig {

    @JsonProperty("ocflversion")
    private String ocflVersion = "1.1";

    @JsonProperty("storagerootextensions")
    private String storageRootExtensionFolder = "";

    @JsonProperty("digest")
    private String digest = "sha512";

    public InitConfig() {}

    public String getOcflVersion() {
        return ocflVersion;
    }

    public void setOcflVersion(String ocflVersion) {
        this.ocflVersion = ocflVersion;
    }

    public String getStorageRootExtensionFolder() {
        return storageRootExtensionFolder;
    }

    public void setStorageRootExtensionFolder(String storageRootExtensionFolder) {
        this.storageRootExtensionFolder = storageRootExtensionFolder;
    }

    public String getDigest() {
        return digest;
    }

    public void setDigest(String digest) {
        this.digest = digest;
    }

    @Override
    public String toString() {
        return "InitConfig{" +
                "ocflVersion='" + ocflVersion + '\'' +
                ", storageRootExtensionFolder='" + storageRootExtensionFolder + '\'' +
                ", digest='" + digest + '\'' +
                '}';
    }
}
