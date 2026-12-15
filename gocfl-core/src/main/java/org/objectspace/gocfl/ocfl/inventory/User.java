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
package org.objectspace.gocfl.ocfl.inventory;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.UserV11;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;

import java.io.Serializable;

/**
 * Contract for author/committer metadata associated with an OCFL object version.
 * <p>
 * Contains:
 * <ul>
 *   <li>{@code name}: Full name or user identifier of the author (mandatory if user block present)</li>
 *   <li>{@code address}: Email address or URI identifying the author (e.g. {@code "mailto:alice@example.org"} or {@code "https://orcid.org/..."})</li>
 * </ul>
 *
 * @see <a href="https://ocfl.io/1.1/spec/#version">OCFL 1.1 Version Block</a>
 * @see Version
 */
@JsonDeserialize(as = UserV11.class)
public interface User extends Serializable {

    /**
     * Returns the name of the author or committer.
     *
     * @return author name
     */
    String getName();

    /**
     * Sets the name of the author or committer.
     *
     * @param name author name
     */
    void setName(String name);

    /**
     * Fluent setter for author name.
     *
     * @param name author name
     * @return this user instance for method chaining
     */
    User withName(String name);

    /**
     * Returns the address (mailto URI or identifier) of the author.
     *
     * @return author address string
     */
    String getAddress();

    /**
     * Sets the address of the author.
     *
     * @param address author address (e.g. {@code "mailto:alice@example.org"})
     */
    void setAddress(String address);

    /**
     * Fluent setter for author address.
     *
     * @param address author address
     * @return this user instance for method chaining
     */
    User withAddress(String address);

    /**
     * Validates user metadata against OCFL specification rules (presence of name, valid URI/mailto format).
     *
     * @param version version number context
     * @param status validation status collector
     */
    void validate(VersionNumber version, ValidationStatus status);

    /**
     * Creates a new empty default user.
     *
     * @return a new user
     */
    static User create() {
        return new UserV11();
    }

    /**
     * Creates a new user with the specified name and address.
     *
     * @param name author name
     * @param address author address (e.g. {@code "mailto:alice@example.org"})
     * @return a new user
     */
    static User of(String name, String address) {
        return new UserV11(name, address);
    }
}
