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
package org.objectspace.gocfl.extensions.indexer;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.objectspace.indexer.model.ResultV2;

/**
 * Result wrapper providing OCFL-specific metadata behavior such as obfuscation.
 *
 * @author Juergen Enge
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class IndexerResult extends ResultV2 {

    /**
     * Default constructor.
     */
    public IndexerResult() {
        super();
    }

    /**
     * Constructs an {@link IndexerResult} by copying fields from a {@link ResultV2}.
     *
     * @param result result instance to copy
     */
    public IndexerResult(ResultV2 result) {
        super();
        if (result != null) {
            merge(result);
        }
    }

    /**
     * Clears sensitive metadata and error details to protect privacy in exported or shared inventories.
     */
    public void obfuscate() {
        if (getMetadata() != null) {
            getMetadata().clear();
        }
        if (getErrors() != null) {
            getErrors().clear();
        }
    }
}
