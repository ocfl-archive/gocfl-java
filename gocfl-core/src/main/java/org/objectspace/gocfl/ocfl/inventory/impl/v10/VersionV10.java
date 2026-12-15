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
package org.objectspace.gocfl.ocfl.inventory.impl.v10;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.objectspace.gocfl.ocfl.inventory.State;
import org.objectspace.gocfl.ocfl.inventory.User;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.inventory.impl.AbstractVersion;

import java.io.Serial;
import java.time.OffsetDateTime;

/**
 * OCFL 1.0 Version entry.
 */
public class VersionV10 extends AbstractVersion {

    @Serial
    private static final long serialVersionUID = 1L;

    public VersionV10() {
        super();
        this.user = new UserV10();
        this.state = new StateV10();
    }

    public VersionV10(VersionNumber versionNumber) {
        super(versionNumber);
        this.user = new UserV10();
        this.state = new StateV10();
    }

    @JsonCreator
    public VersionV10(
            @JsonProperty("created") OffsetDateTime created,
            @JsonProperty("message") String message,
            @JsonProperty("user") User user,
            @JsonProperty("state") State state) {
        super(created, message, user != null ? user : new UserV10(), state != null ? state : new StateV10());
    }
}
