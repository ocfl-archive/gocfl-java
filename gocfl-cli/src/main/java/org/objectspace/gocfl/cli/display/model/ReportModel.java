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

import java.util.List;
import java.util.Map;

/**
 * Model representing the Printable Archive Report.
 */
public record ReportModel(
        String title,
        String id,
        String storageroot,
        String gocfl,
        String created,
        boolean polyfilled,
        Map<String, VersionInfoModel> versions,
        List<FileInfoModel> manifest,
        int numFiles,
        int differentFiles,
        long size,
        String sizeStr,
        int noSizeFiles,
        int noMimeTypeFiles,
        int noPronomFiles,
        Map<String, Integer> mimeTypes,
        Map<String, Integer> pronoms,
        List<AreaStatModel> areaStats
) {}
