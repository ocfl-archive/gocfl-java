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
package org.objectspace.gocfl.ocfl.extension.hook;

import org.objectspace.gocfl.ocfl.extension.Extension;

import java.io.IOException;

/**
 * Hook interface for lifecycle events when content files are added, updated, or removed in an object version.
 */
public interface ExtensionContentChange extends Extension {

    String HOOK_NAME = "ContentChange";

    default void addFileBefore(String path, String area) throws IOException {}
    default void updateFileBefore(String path, String area) throws IOException {}
    default void deleteFileBefore(String path, String area) throws IOException {}

    default void addFileAfter(String path, String area) throws IOException {}
    default void updateFileAfter(String path, String area) throws IOException {}
    default void deleteFileAfter(String path, String area) throws IOException {}
}
