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
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import org.objectspace.gocfl.ocfl.inventory.*;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.StateV11;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.UserV11;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;

import java.io.Serial;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;

/**
 * Base implementation for an OCFL version entry.
 */
public abstract class AbstractVersion implements Version {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Creation timestamp truncated to seconds.
     */
    @JsonProperty("created")
    @JsonSerialize(using = Version.OffsetDateTimeSerializer.class)
    @JsonDeserialize(using = Version.OffsetDateTimeDeserializer.class)
    protected OffsetDateTime created;

    /**
     * Commit or change description message.
     */
    @JsonProperty("message")
    protected String message;

    /**
     * Author or committer user metadata.
     */
    @JsonProperty("user")
    protected User user;

    /**
     * Logical file state snapshot mapping digests to paths.
     */
    @JsonProperty("state")
    protected State state;

    /**
     * Transient version number context.
     */
    protected transient VersionNumber versionNumber;

    /**
     * Constructs a new Version with current UTC timestamp and default empty state and user.
     */
    protected AbstractVersion() {
        this.created = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS);
        this.message = "";
        this.user = new UserV11();
        this.state = new StateV11();
    }

    /**
     * Constructs a new Version initialized with the specified version number.
     *
     * @param versionNumber version number context
     */
    protected AbstractVersion(VersionNumber versionNumber) {
        this();
        this.versionNumber = versionNumber;
    }

    /**
     * Constructs a Version with full metadata and state.
     *
     * @param created creation timestamp
     * @param message commit message
     * @param user author user
     * @param state logical state snapshot
     */
    protected AbstractVersion(OffsetDateTime created, String message, User user, State state) {
        this.created = created != null ? created.truncatedTo(ChronoUnit.SECONDS) : OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS);
        this.message = message != null ? message : "";
        this.user = user != null ? user : new UserV11();
        this.state = state != null ? state : new StateV11();
    }

    @Override
    public OffsetDateTime getCreated() {
        return created;
    }

    @Override
    public void setCreated(OffsetDateTime created) {
        this.created = created != null ? created.truncatedTo(ChronoUnit.SECONDS) : null;
    }

    @Override
    public Version withCreated(OffsetDateTime created) {
        setCreated(created);
        return this;
    }

    @Override
    public String getMessage() {
        return message;
    }

    @Override
    public void setMessage(String message) {
        this.message = message != null ? message : "";
    }

    @Override
    public Version withMessage(String message) {
        this.message = message != null ? message : "";
        return this;
    }

    @Override
    public User getUser() {
        return user;
    }

    @Override
    public void setUser(User user) {
        this.user = user != null ? user : new UserV11();
    }

    @Override
    public Version withUser(User user) {
        setUser(user);
        return this;
    }

    @Override
    public Version withUser(String name, String address) {
        this.user = new UserV11(name, address);
        return this;
    }

    @Override
    public State getState() {
        return state;
    }

    @Override
    public void setState(State state) {
        this.state = state != null ? state : new StateV11();
    }

    @Override
    public Version withState(State state) {
        setState(state);
        return this;
    }

    @com.fasterxml.jackson.annotation.JsonIgnore
    @Override
    public VersionNumber getVersionNumber() {
        return versionNumber;
    }

    @Override
    public void setVersionNumber(VersionNumber versionNumber) {
        this.versionNumber = versionNumber;
    }

    @Override
    public Version withVersionNumber(VersionNumber versionNumber) {
        this.versionNumber = versionNumber;
        return this;
    }

    @Override
    public boolean hasFile(String stateFilename) {
        return state != null && state.hasFile(stateFilename);
    }

    @Override
    public String getDigest(String stateFilename) {
        return state != null ? state.getDigest(stateFilename) : null;
    }

    @Override
    public boolean addFile(String stateFilename, String digest) {
        if (state == null) {
            state = new StateV11();
        }
        return state.addFile(stateFilename, digest);
    }

    @Override
    public boolean deleteFile(String stateFilename) {
        return state != null && state.deleteFile(stateFilename);
    }

    @Override
    public boolean renameFile(String oldFilename, String newFilename) {
        return state != null && state.renameFile(oldFilename, newFilename);
    }

    @Override
    public boolean copyFile(String srcFilename, String dstFilename) {
        return state != null && state.copyFile(srcFilename, dstFilename);
    }

    @Override
    public Optional<String> findDigest(String stateFilename) {
        return Optional.ofNullable(getDigest(stateFilename));
    }

    @Override
    public void validate(VersionNumber versionNumber, ValidationStatus status) {
        if (status == null) {
            return;
        }
        if (created == null) {
            status.add(ErrorCode.E049, "Version " + versionNumber + " is missing required 'created' timestamp");
        }
        if (user != null) {
            user.validate(versionNumber, status);
        } else {
            status.add(ErrorCode.W007, "No user specified in version " + versionNumber);
        }
        if (message == null || message.isBlank()) {
            status.add(ErrorCode.W007, "No message specified in version " + versionNumber);
        }
        if (state != null) {
            state.validate(status);
        } else {
            status.add(ErrorCode.E048, "Version " + versionNumber + " is missing required 'state' block");
        }
    }

    @Override
    public void obfuscate(Obfuscatable obfuscatable) {
        if (obfuscatable == null) {
            return;
        }
        try {
            obfuscatable.obfuscate();
        } catch (Exception ignored) {
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Version version)) return false;
        return Objects.equals(created, version.getCreated())
                && Objects.equals(message, version.getMessage())
                && Objects.equals(user, version.getUser())
                && Objects.equals(state, version.getState());
    }

    @Override
    public int hashCode() {
        return Objects.hash(created, message, user, state);
    }

    @Override
    public String toString() {
        return "Version[" + (versionNumber != null ? versionNumber.text() : "?") + ", created=" + created + ", message='" + message + "', user=" + user + ", files=" + (state != null ? state.getFilesFlat().size() : 0) + "]";
    }
}
