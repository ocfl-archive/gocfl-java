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
 * Configuration options for the {@code update} command.
 *
 * @author Juergen Enge
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class UpdateConfig {

    @JsonAlias({"message", "Message"})
    private String message = "update";

    @JsonAlias({"digest", "Digest", "DigestAlgorithm", "digestalgorithm", "digest_algorithm"})
    private String digest = "sha512";

    @JsonAlias({"deduplicate", "Deduplicate"})
    private boolean deduplicate = true;

    @JsonAlias({"nocompress", "NoCompress", "no_compress"})
    private boolean noCompress = true;

    @JsonAlias({"echo", "Echo"})
    private boolean echo = true;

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

    public UpdateConfig() {}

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

    public boolean isEcho() {
        return echo;
    }

    public void setEcho(boolean echo) {
        this.echo = echo;
    }

    public UserConfig getUser() {
        return user;
    }

    public void setUser(UserConfig user) {
        this.user = user;
    }

    @Override
    public String toString() {
        return "UpdateConfig{" +
                "message='" + message + '\'' +
                ", digest='" + digest + '\'' +
                ", deduplicate=" + deduplicate +
                ", noCompress=" + noCompress +
                ", echo=" + echo +
                ", user=" + user +
                '}';
    }
}
