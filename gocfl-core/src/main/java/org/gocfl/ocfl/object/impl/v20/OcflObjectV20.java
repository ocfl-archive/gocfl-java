package org.gocfl.ocfl.object.impl.v20;

import org.gocfl.ocfl.object.ObjectFactory;
import org.gocfl.ocfl.object.impl.AbstractOcflObject;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * OCFL v2.0 implementation of {@link org.gocfl.ocfl.object.OcflObject}.
 */
public class OcflObjectV20 extends AbstractOcflObject {

    /**
     * Constructs a new {@code OcflObjectV20} with default factory {@link ObjectFactoryV20#INSTANCE}.
     */
    public OcflObjectV20() {
        this(ObjectFactoryV20.INSTANCE);
    }

    /**
     * Constructs a new {@code OcflObjectV20} with a custom factory.
     *
     * @param factory object factory
     */
    public OcflObjectV20(ObjectFactory factory) {
        super(OcflVersion.V2_0, factory);
    }
}
