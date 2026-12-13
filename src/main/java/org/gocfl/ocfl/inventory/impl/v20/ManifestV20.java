package org.gocfl.ocfl.inventory.impl.v20;

import com.fasterxml.jackson.annotation.JsonCreator;
import org.gocfl.ocfl.inventory.impl.AbstractManifest;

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
