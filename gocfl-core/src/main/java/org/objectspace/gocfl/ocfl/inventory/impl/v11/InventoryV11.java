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
package org.objectspace.gocfl.ocfl.inventory.impl.v11;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.objectspace.gocfl.ocfl.inventory.*;
import org.objectspace.gocfl.ocfl.inventory.impl.AbstractInventory;

import java.io.Serial;

/**
 * Concrete implementation of an OCFL 1.1 Inventory document (standard default version).
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class InventoryV11 extends AbstractInventory {

    @Serial
    private static final long serialVersionUID = 1L;

    public InventoryV11() {
        super();
        this.type = InventorySpec.SPEC_1_1.getUrl();
    }

    public InventoryV11(String id, DigestAlgorithm digestAlgorithm) {
        super();
        this.id = id != null ? id : "";
        this.type = InventorySpec.SPEC_1_1.getUrl();
        this.digestAlgorithm = digestAlgorithm != null ? digestAlgorithm : DigestAlgorithm.SHA512;
    }

    @JsonCreator
    public InventoryV11(
            @JsonProperty("id") String id,
            @JsonProperty("type") String type,
            @JsonProperty("digestAlgorithm") DigestAlgorithm digestAlgorithm,
            @JsonProperty("head") VersionNumber head,
            @JsonProperty("contentDirectory") String contentDirectory,
            @JsonProperty("manifest") Manifest manifest,
            @JsonProperty("versions") Versions versions,
            @JsonProperty("fixity") Fixity fixity) {
        super(id, type != null ? type : InventorySpec.SPEC_1_1.getUrl(), digestAlgorithm, head, contentDirectory, manifest, versions, fixity);
    }
}
