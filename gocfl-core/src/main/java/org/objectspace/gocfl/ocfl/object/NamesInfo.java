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
package org.objectspace.gocfl.ocfl.object;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Encapsulates the different path representations of a file within an OCFL object version.
 */
public class NamesInfo {

    private final List<String> externalPaths;
    private final String internalPath;
    private final String manifestPath;

    /**
     * Constructs a new NamesInfo instance.
     *
     * @param externalPaths external source file paths
     * @param internalPath  logical internal path in the version state
     * @param manifestPath  physical stored path in the object manifest / content directory
     */
    public NamesInfo(List<String> externalPaths, String internalPath, String manifestPath) {
        this.externalPaths = externalPaths != null ? Collections.unmodifiableList(new ArrayList<>(externalPaths)) : Collections.emptyList();
        this.internalPath = internalPath != null ? internalPath : "";
        this.manifestPath = manifestPath != null ? manifestPath : "";
    }

    public List<String> getExternalPaths() {
        return externalPaths;
    }

    public String getInternalPath() {
        return internalPath;
    }

    public String getManifestPath() {
        return manifestPath;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof NamesInfo namesInfo)) return false;
        return Objects.equals(externalPaths, namesInfo.externalPaths) &&
                Objects.equals(internalPath, namesInfo.internalPath) &&
                Objects.equals(manifestPath, namesInfo.manifestPath);
    }

    @Override
    public int hashCode() {
        return Objects.hash(externalPaths, internalPath, manifestPath);
    }

    @Override
    public String toString() {
        return String.format("NamesInfo[internal='%s', manifest='%s', external=%s]", internalPath, manifestPath, externalPaths);
    }
}
