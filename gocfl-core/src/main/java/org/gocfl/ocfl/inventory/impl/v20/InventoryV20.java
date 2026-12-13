package org.gocfl.ocfl.inventory.impl.v20;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.gocfl.ocfl.inventory.*;
import org.gocfl.ocfl.inventory.impl.AbstractInventory;

import java.io.Serial;

/**
 * Concrete implementation of an OCFL 2.0 Inventory document.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class InventoryV20 extends AbstractInventory {

    @Serial
    private static final long serialVersionUID = 1L;

    public InventoryV20() {
        super();
        this.type = InventorySpec.SPEC_2_0.getUrl();
    }

    public InventoryV20(String id, DigestAlgorithm digestAlgorithm) {
        super();
        this.id = id != null ? id : "";
        this.type = InventorySpec.SPEC_2_0.getUrl();
        this.digestAlgorithm = digestAlgorithm != null ? digestAlgorithm : DigestAlgorithm.SHA512;
    }

    @JsonCreator
    public InventoryV20(
            @JsonProperty("id") String id,
            @JsonProperty("type") String type,
            @JsonProperty("digestAlgorithm") DigestAlgorithm digestAlgorithm,
            @JsonProperty("head") VersionNumber head,
            @JsonProperty("contentDirectory") String contentDirectory,
            @JsonProperty("manifest") Manifest manifest,
            @JsonProperty("versions") Versions versions,
            @JsonProperty("fixity") Fixity fixity) {
        super(id, type != null ? type : InventorySpec.SPEC_2_0.getUrl(), digestAlgorithm, head, contentDirectory, manifest, versions, fixity);
    }
}
