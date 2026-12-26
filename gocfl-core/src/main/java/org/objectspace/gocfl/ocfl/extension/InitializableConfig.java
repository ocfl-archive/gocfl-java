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
package org.objectspace.gocfl.ocfl.extension;

import org.objectspace.gocfl.ocfl.logger.OcflLogger;

import java.io.IOException;

/**
 * Optional interface for extensions supporting generation of default configuration templates or scripts.
 */
public interface InitializableConfig {

    /**
     * Initializes default configuration templates or scripts in the target directory.
     *
     * @param scriptFolder target script directory
     * @param logger       OCFL logger
     * @return structured initialization result containing generated values and notices
     * @throws IOException if initialization fails
     */
    AutoconfigResult initConfig(String scriptFolder, OcflLogger logger) throws IOException;
}
