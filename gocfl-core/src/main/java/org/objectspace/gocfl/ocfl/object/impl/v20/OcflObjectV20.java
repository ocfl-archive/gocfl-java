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
package org.objectspace.gocfl.ocfl.object.impl.v20;

import org.objectspace.gocfl.ocfl.object.ObjectFactory;
import org.objectspace.gocfl.ocfl.object.impl.AbstractOcflObject;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

/**
 * OCFL v2.0 implementation of {@link org.objectspace.gocfl.ocfl.object.OcflObject}.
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
