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
package org.objectspace.gocfl.ocfl.repository;

import java.time.OffsetDateTime;

/**
 * Metadata descriptor for an OCFL object version commit.
 *
 * @param message     commit message describing the version changes
 * @param userName    name of the user creating the version
 * @param userAddress email or URI address of the user creating the version
 * @param created     optional creation timestamp (defaults to {@link OffsetDateTime#now()} if null)
 */
public record VersionInfo(String message, String userName, String userAddress, OffsetDateTime created) {

    public VersionInfo {
        if (created == null) {
            created = OffsetDateTime.now();
        }
    }

    /**
     * Creates a {@code VersionInfo} with message, user name, and address.
     *
     * @param message     commit message
     * @param userName    committer name
     * @param userAddress committer address
     * @return VersionInfo instance
     */
    public static VersionInfo of(String message, String userName, String userAddress) {
        return new VersionInfo(message, userName, userAddress, OffsetDateTime.now());
    }

    /**
     * Creates a {@code VersionInfo} with only a commit message.
     * Default placeholder user information is applied.
     *
     * @param message commit message
     * @return VersionInfo instance
     */
    public static VersionInfo of(String message) {
        return new VersionInfo(message, "gocfl", "gocfl@localhost", OffsetDateTime.now());
    }

    /**
     * Creates an empty default {@code VersionInfo}.
     *
     * @return VersionInfo instance
     */
    public static VersionInfo empty() {
        return new VersionInfo("Auto-commit", "gocfl", "gocfl@localhost", OffsetDateTime.now());
    }
}
