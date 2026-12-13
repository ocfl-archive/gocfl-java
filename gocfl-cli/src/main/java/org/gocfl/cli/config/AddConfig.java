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
 * Configuration options for the {@code add} command.
 *
 * @author Juergen Enge
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AddConfig {

    @JsonAlias({"message", "Message"})
    private String message = "initial commit";

    @JsonAlias({"digest", "Digest", "DigestAlgorithm", "digestalgorithm", "digest_algorithm"})
    private String digest = "sha512";

    @JsonAlias({"fixity", "Fixity"})
    @JsonDeserialize(using = StringListDeserializer.class)
    private List<String> fixity = new ArrayList<>(List.of("sha256", "sha1", "md5"));

    @JsonAlias({"objectextensions", "ObjectExtensions", "object_extensions", "objectExtensionFolder"})
    private String objectExtensionFolder = "";

    @JsonAlias({"deduplicate", "Deduplicate"})
    private boolean deduplicate = false;

    @JsonAlias({"nocompress", "NoCompress", "no_compress"})
    private boolean noCompress = true;

    @JsonAlias({"user", "User"})
    private UserConfig user = new UserConfig();

    @JsonAlias({"username", "UserName", "user_name"})
    public void setUserName(String name) {
        if (this.user == null) {
            this.user = new UserConfig();
        }
        this.user.setName(name);
    }

    @JsonAlias({"useraddress", "UserAddress", "user_address"})
    public void setUserAddress(String address) {
        if (this.user == null) {
            this.user = new UserConfig();
        }
        this.user.setAddress(address);
    }

    public AddConfig() {}

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getDigest() {
        return digest;
    }

    public void setDigest(String digest) {
        this.digest = digest;
    }

    public List<String> getFixity() {
        return fixity;
    }

    public void setFixity(List<String> fixity) {
        this.fixity = fixity;
    }

    public String getObjectExtensionFolder() {
        return objectExtensionFolder;
    }

    public void setObjectExtensionFolder(String objectExtensionFolder) {
        this.objectExtensionFolder = objectExtensionFolder;
    }

    public boolean isDeduplicate() {
        return deduplicate;
    }

    public void setDeduplicate(boolean deduplicate) {
        this.deduplicate = deduplicate;
    }

    public boolean isNoCompress() {
        return noCompress;
    }

    public void setNoCompress(boolean noCompress) {
        this.noCompress = noCompress;
    }

    public UserConfig getUser() {
        return user;
    }

    public void setUser(UserConfig user) {
        this.user = user;
    }

    @Override
    public String toString() {
        return "AddConfig{" +
                "message='" + message + '\'' +
                ", digest='" + digest + '\'' +
                ", fixity=" + fixity +
                ", objectExtensionFolder='" + objectExtensionFolder + '\'' +
                ", deduplicate=" + deduplicate +
                ", noCompress=" + noCompress +
                ", user=" + user +
                '}';
    }
}
