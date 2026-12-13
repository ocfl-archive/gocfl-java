package org.gocfl.ocfl.inventory.impl.v20;

import com.fasterxml.jackson.annotation.JsonCreator;
import org.gocfl.ocfl.inventory.impl.AbstractFixity;

import java.io.Serial;
import java.util.List;
import java.util.Map;

/**
 * OCFL 2.0 Fixity block.
 */
public class FixityV20 extends AbstractFixity {

    @Serial
    private static final long serialVersionUID = 1L;

    public FixityV20() {
        super();
    }

    @JsonCreator
    public FixityV20(Map<String, Map<String, List<String>>> map) {
        super(map);
    }
}
