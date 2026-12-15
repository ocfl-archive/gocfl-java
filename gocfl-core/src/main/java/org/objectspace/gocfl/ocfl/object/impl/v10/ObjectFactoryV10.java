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
package org.objectspace.gocfl.ocfl.object.impl.v10;

import org.objectspace.gocfl.ocfl.object.Extractor;
import org.objectspace.gocfl.ocfl.object.Initializer;
import org.objectspace.gocfl.ocfl.object.Loader;
import org.objectspace.gocfl.ocfl.object.ObjectFactory;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.Validator;
import org.objectspace.gocfl.ocfl.object.VersionFsMap;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.object.impl.DefaultObjectExtractor;
import org.objectspace.gocfl.ocfl.object.impl.DefaultObjectInitializer;
import org.objectspace.gocfl.ocfl.object.impl.DefaultObjectLoader;
import org.objectspace.gocfl.ocfl.object.impl.DefaultObjectValidator;
import org.objectspace.gocfl.ocfl.object.impl.DefaultVersionFsMap;
import org.objectspace.gocfl.ocfl.object.impl.DefaultVersionWriter;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

/**
 * Factory for OCFL v1.0 objects.
 */
public final class ObjectFactoryV10 implements ObjectFactory {

    public static final ObjectFactoryV10 INSTANCE = new ObjectFactoryV10();

    private ObjectFactoryV10() {
    }

    @Override
    public OcflVersion getVersion() {
        return OcflVersion.V1_0;
    }

    @Override
    public OcflObject newObject() {
        return new OcflObjectV10(this);
    }

    @Override
    public Loader newLoader() {
        return new DefaultObjectLoader();
    }

    @Override
    public Initializer newInitializer() {
        return new DefaultObjectInitializer();
    }

    @Override
    public Validator newValidator() {
        return new DefaultObjectValidator();
    }

    @Override
    public Extractor newExtractor() {
        return new DefaultObjectExtractor();
    }

    @Override
    public VersionWriter newVersionWriter() {
        return new DefaultVersionWriter();
    }

    @Override
    public VersionFsMap newVersionFsMap() {
        return new DefaultVersionFsMap();
    }
}
