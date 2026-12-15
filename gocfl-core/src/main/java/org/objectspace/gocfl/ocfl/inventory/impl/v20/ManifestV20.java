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
import org.objectspace.gocfl.ocfl.inventory.impl.AbstractManifest;

import java.io.Serial;
import java.util.List;
import java.util.Map;

/**
 * OCFL 2.0 Manifest.
 */
public class ManifestV20 extends AbstractManifest {

    @Serial
    private static final long serialVersionUID = 1L;

    public ManifestV20() {
        super();
    }

    @JsonCreator
    public ManifestV20(Map<String, List<String>> map) {
        super(map);
    }
}
