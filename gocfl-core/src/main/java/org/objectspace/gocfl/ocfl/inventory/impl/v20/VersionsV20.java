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
package org.objectspace.gocfl.ocfl.inventory.impl.v20;

import com.fasterxml.jackson.annotation.JsonCreator;
import org.objectspace.gocfl.ocfl.inventory.Version;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.inventory.impl.AbstractVersions;

import java.io.Serial;
import java.util.Map;

/**
 * OCFL 2.0 Versions collection.
 */
public class VersionsV20 extends AbstractVersions {

    @Serial
    private static final long serialVersionUID = 1L;

    public VersionsV20() {
        super();
    }

    @JsonCreator
    public VersionsV20(Map<String, Version> map) {
        super(map);
    }

    @Override
    public Version newVersion(String message, String userName, String userAddress) {
        VersionNumber nextVn;
        Version prevVersion = null;

        if (versionMap.isEmpty()) {
            nextVn = VersionNumber.V1;
        } else {
            VersionNumber latest = versionMap.lastKey();
            nextVn = latest.next();
            prevVersion = versionMap.get(latest);
        }

        Version newVer = new VersionV20(nextVn);
        if (message != null) {
            newVer.setMessage(message);
        }
        if (userName != null || userAddress != null) {
            newVer.withUser(userName != null ? userName : "", userAddress != null ? userAddress : "");
        }
        if (prevVersion != null && prevVersion.getState() != null) {
            newVer.getState().copyFrom(prevVersion.getState());
        }

        versionMap.put(nextVn, newVer);
        return newVer;
    }
}
