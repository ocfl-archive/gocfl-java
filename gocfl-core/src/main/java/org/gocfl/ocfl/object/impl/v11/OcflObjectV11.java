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
package org.gocfl.ocfl.object.impl.v11;

import org.gocfl.ocfl.object.ObjectFactory;
import org.gocfl.ocfl.object.impl.AbstractOcflObject;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * OCFL v1.1 implementation of {@link org.gocfl.ocfl.object.OcflObject}.
 */
public class OcflObjectV11 extends AbstractOcflObject {

    /**
     * Constructs a new {@code OcflObjectV11} with default factory {@link ObjectFactoryV11#INSTANCE}.
     */
    public OcflObjectV11() {
        this(ObjectFactoryV11.INSTANCE);
    }

    /**
     * Constructs a new {@code OcflObjectV11} with a custom factory.
     *
     * @param factory object factory
     */
    public OcflObjectV11(ObjectFactory factory) {
        super(OcflVersion.V1_1, factory);
    }
}
