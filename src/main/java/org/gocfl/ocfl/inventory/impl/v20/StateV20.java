package org.gocfl.ocfl.inventory.impl.v20;

import com.fasterxml.jackson.annotation.JsonCreator;
import org.gocfl.ocfl.inventory.impl.AbstractState;

import java.io.Serial;
import java.util.List;
import java.util.Map;

/**
 * OCFL 2.0 logical State.
 */
public class StateV20 extends AbstractState {

    @Serial
    private static final long serialVersionUID = 1L;

    public StateV20() {
        super();
    }

    @JsonCreator
    public StateV20(Map<String, List<String>> map) {
        super(map);
    }
}
