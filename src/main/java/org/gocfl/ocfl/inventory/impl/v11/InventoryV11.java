package org.gocfl.ocfl.inventory.impl.v11;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.gocfl.ocfl.inventory.*;
import org.gocfl.ocfl.inventory.impl.AbstractInventory;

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
