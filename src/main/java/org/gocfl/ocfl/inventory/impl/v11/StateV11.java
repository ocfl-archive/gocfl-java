package org.gocfl.ocfl.inventory.impl.v11;

import com.fasterxml.jackson.annotation.JsonCreator;
import org.gocfl.ocfl.inventory.impl.AbstractState;

import java.io.Serial;
import java.util.List;
import java.util.Map;

/**
 * OCFL 1.1 logical State.
 */
public class StateV11 extends AbstractState {

    @Serial
    private static final long serialVersionUID = 1L;

    public StateV11() {
        super();
    }

    @JsonCreator
    public StateV11(Map<String, List<String>> map) {
        super(map);
    }
}
