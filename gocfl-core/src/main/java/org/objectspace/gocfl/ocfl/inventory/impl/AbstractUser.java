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
package org.objectspace.gocfl.ocfl.inventory.impl;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.objectspace.gocfl.ocfl.inventory.User;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;

import java.io.Serial;
import java.net.URI;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Base implementation for OCFL User metadata.
 */
public abstract class AbstractUser implements User {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final Pattern MAILTO_PATTERN = Pattern.compile("^mailto:[^@]+@[^@]+$", Pattern.CASE_INSENSITIVE);

    /**
     * Author or committer name.
     */
    @JsonProperty("name")
    protected String name;

    /**
     * Author email or URI address.
     */
    @JsonProperty("address")
    protected String address;

    /**
     * Constructs a new empty User metadata instance.
     */
    protected AbstractUser() {
        this("", "");
    }

    /**
     * Constructs a User with the given name and address.
     *
     * @param name author name
     * @param address author email or URI address
     */
    protected AbstractUser(String name, String address) {
        this.name = name != null ? name : "";
        this.address = address != null ? address : "";
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public void setName(String name) {
        this.name = name != null ? name : "";
    }

    @Override
    public User withName(String name) {
        this.name = name != null ? name : "";
        return this;
    }

    @Override
    public String getAddress() {
        return address;
    }

    @Override
    public void setAddress(String address) {
        this.address = address != null ? address : "";
    }

    @Override
    public User withAddress(String address) {
        this.address = address != null ? address : "";
        return this;
    }

    @Override
    public void validate(VersionNumber version, ValidationStatus status) {
        if (status == null) {
            return;
        }
        String verStr = version != null ? version.text() : "unknown";
        if (name == null || name.isBlank()) {
            if (address == null || address.isBlank()) {
                status.add(ErrorCode.W007, "No user specified in version " + verStr);
            } else {
                status.add(ErrorCode.E054, "Missing user name in version " + verStr);
            }
        }
        if (address == null || address.isBlank()) {
            if (name != null && !name.isBlank()) {
                status.add(ErrorCode.W008, "No user address in version " + verStr);
            }
        } else {
            String addr = address.trim();
            if (!MAILTO_PATTERN.matcher(addr).matches()) {
                try {
                    URI uri = URI.create(addr);
                    if (uri.getScheme() == null || uri.getScheme().isBlank()) {
                        status.add(ErrorCode.W009, "User address is not a valid URI in version " + verStr + ": " + addr);
                    }
                } catch (Exception e) {
                    status.add(ErrorCode.W009, "Cannot parse user address in version " + verStr + ": " + addr);
                }
            }
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User user)) return false;
        return Objects.equals(name, user.getName()) && Objects.equals(address, user.getAddress());
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, address);
    }

    @Override
    public String toString() {
        if (address != null && !address.isBlank()) {
            return name + " <" + address + ">";
        }
        return name != null ? name : "";
    }
}
