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
 * AES encryption configuration.
 *
 * @author Juergen Enge
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AesConfig {

    @JsonAlias({"enable", "Enable", "AES"})
    private boolean enable = false;

    @JsonAlias({"key", "Key"})
    private String key = "";

    @JsonAlias({"keepassfile", "KeePassFile", "keepass_file"})
    private String keepassFile = "";

    @JsonAlias({"keepassentry", "KeePassEntry", "keepass_entry"})
    private String keepassEntry = "";

    @JsonAlias({"keepasskey", "KeePassKey", "keepass_key"})
    private String keepassKey = "";

    @JsonAlias({"iv", "IV"})
    private String iv = "";

    public AesConfig() {}

    public boolean isEnable() {
        return enable;
    }

    public void setEnable(boolean enable) {
        this.enable = enable;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getKeepassFile() {
        return keepassFile;
    }

    public void setKeepassFile(String keepassFile) {
        this.keepassFile = keepassFile;
    }

    public String getKeepassEntry() {
        return keepassEntry;
    }

    public void setKeepassEntry(String keepassEntry) {
        this.keepassEntry = keepassEntry;
    }

    public String getKeepassKey() {
        return keepassKey;
    }

    public void setKeepassKey(String keepassKey) {
        this.keepassKey = keepassKey;
    }

    public String getIv() {
        return iv;
    }

    public void setIv(String iv) {
        this.iv = iv;
    }

    @Override
    public String toString() {
        return "AesConfig{" +
                "enable=" + enable +
                ", keepassFile='" + keepassFile + '\'' +
                ", keepassEntry='" + keepassEntry + '\'' +
                '}';
    }
}
