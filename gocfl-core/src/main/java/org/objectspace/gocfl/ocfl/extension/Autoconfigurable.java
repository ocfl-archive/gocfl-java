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
 * Optional interface for extensions supporting automated configuration based on host environment probing.
 */
public interface Autoconfigurable {

    /**
     * Probes the environment and returns autoconfigured parameters together with structured diagnostic notices.
     *
     * @param logger OCFL logger
     * @return structured autoconfiguration result containing values and notices
     * @throws IOException if autoconfiguration fails
     */
    AutoconfigResult autoconfig(OcflLogger logger) throws IOException;
}
