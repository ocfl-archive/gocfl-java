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
 * Configuration options for the {@code init} command.
 *
 * @author Juergen Enge
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class InitConfig {

    @JsonAlias({"ocflversion", "OCFLVersion", "ocfl_version", "version"})
    private String ocflVersion = "1.1";

    @JsonAlias({"storagerootextensions", "StorageRootExtensions", "storageroot_extensions", "storageRootExtensions", "StoragerootExtensions"})
    private String storageRootExtensionFolder = "";

    @JsonAlias({"digest", "Digest", "DigestAlgorithm", "digestalgorithm", "digest_algorithm"})
    private String digest = "sha512";

    @JsonAlias({"nocompress", "NoCompress", "no_compress"})
    private boolean noCompress = false;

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

    public boolean isNoCompress() {
        return noCompress;
    }

    public void setNoCompress(boolean noCompress) {
        this.noCompress = noCompress;
    }

    @Override
    public String toString() {
        return "InitConfig{" +
                "ocflVersion='" + ocflVersion + '\'' +
                ", storageRootExtensionFolder='" + storageRootExtensionFolder + '\'' +
                ", digest='" + digest + '\'' +
                ", noCompress=" + noCompress +
                '}';
    }
}
