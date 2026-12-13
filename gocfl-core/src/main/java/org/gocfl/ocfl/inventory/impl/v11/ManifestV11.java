package org.gocfl.ocfl.inventory.impl.v11;

import com.fasterxml.jackson.annotation.JsonCreator;
import org.gocfl.ocfl.inventory.impl.AbstractManifest;

import java.io.Serial;
import java.util.List;
import java.util.Map;

/**
 * OCFL 1.1 Manifest.
 */
public class ManifestV11 extends AbstractManifest {

    @Serial
    private static final long serialVersionUID = 1L;

    public ManifestV11() {
        super();
    }

    @JsonCreator
    public ManifestV11(Map<String, List<String>> map) {
        super(map);
    }
}
