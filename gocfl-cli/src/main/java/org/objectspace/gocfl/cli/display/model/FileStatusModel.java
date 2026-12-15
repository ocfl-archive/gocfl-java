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
package org.objectspace.gocfl.cli.display.model;

import java.util.Map;

/**
 * File change status within a version (NEW, UPDATED, DELETED, UNCHANGED).
 */
public record FileStatusModel(
        String name,
        String checksum,
        String status,
        String pronom,
        String mimetype,
        long size,
        String sizeStr,
        String extension,
        Map<String, Object> indexer
) {
    public String safePronom() {
        return pronom != null ? pronom : "";
    }

    public String safeMimetype() {
        return mimetype != null ? mimetype : "";
    }
}
