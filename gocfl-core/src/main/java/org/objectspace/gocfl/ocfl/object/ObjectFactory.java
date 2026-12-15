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
package org.objectspace.gocfl.ocfl.object;

import org.objectspace.gocfl.ocfl.object.impl.DefaultObjectFactory;
import org.objectspace.gocfl.ocfl.object.impl.v10.ObjectFactoryV10;
import org.objectspace.gocfl.ocfl.object.impl.v11.ObjectFactoryV11;
import org.objectspace.gocfl.ocfl.object.impl.v20.ObjectFactoryV20;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

/**
 * Factory interface for creating versions of {@link OcflObject}, {@link Loader}, {@link Initializer},
 * {@link Validator}, {@link Extractor}, {@link VersionWriter}, and {@link VersionFsMap}.
 */
public interface ObjectFactory {

    /**
     * Returns the OCFL specification version associated with this factory.
     *
     * @return OCFL version
     */
    OcflVersion getVersion();

    /**
     * Creates a new uninitialized {@link OcflObject} instance.
     *
     * @return new object instance
     */
    OcflObject newObject();

    /**
     * Creates a new {@link Loader} instance for this version.
     *
     * @return new loader
     */
    Loader newLoader();

    /**
     * Creates a new {@link Initializer} instance for this version.
     *
     * @return new initializer
     */
    Initializer newInitializer();

    /**
     * Creates a new {@link Validator} instance for this version.
     *
     * @return new validator
     */
    Validator newValidator();

    /**
     * Creates a new {@link Extractor} instance for this version.
     *
     * @return new extractor
     */
    Extractor newExtractor();

    /**
     * Creates a new {@link VersionWriter} instance for this version.
     *
     * @return new version writer
     */
    VersionWriter newVersionWriter();

    /**
     * Creates a new {@link VersionFsMap} instance for this version.
     *
     * @return new version FS map
     */
    VersionFsMap newVersionFsMap();

    /**
     * Returns the appropriate {@link ObjectFactory} for the specified OCFL version.
     *
     * @param version OCFL version
     * @return object factory for version
     */
    static ObjectFactory forVersion(OcflVersion version) {
        if (version == null) {
            version = OcflVersion.DEFAULT;
        }
        return switch (version) {
            case V1_0 -> ObjectFactoryV10.INSTANCE;
            case V1_1 -> ObjectFactoryV11.INSTANCE;
            case V2_0 -> ObjectFactoryV20.INSTANCE;
            default -> new DefaultObjectFactory(version);
        };
    }
}
