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
/**
 * High-level orchestration facade and main entry point for the Oxford Common File Layout (OCFL) library.
 * <p>
 * The {@link org.objectspace.gocfl.ocfl.Ocfl} class provides unified, high-level convenience methods for:
 * <ul>
 *   <li>Loading existing OCFL Objects and Storage Roots with automatic specification version detection
 *       ({@code loadObject}, {@code loadStorageRoot}).</li>
 *   <li>Initializing new OCFL Objects and Storage Roots ({@code initObject}, {@code initStorageRoot}).</li>
 *   <li>Validating OCFL Object structure, manifests, and fixity checks ({@code validateObject}).</li>
 *   <li>Extracting version contents and state snapshots into target filesystems ({@code extract}).</li>
 *   <li>Extracting flat, indexed, or obfuscated object metadata summaries ({@code extractMetadata}).</li>
 *   <li>Detecting OCFL specification versions from storage directories ({@code detectObjectVersion},
 *       {@code detectStorageRootVersion}).</li>
 * </ul>
 *
 * @see org.objectspace.gocfl.ocfl.Ocfl
 * @see org.objectspace.gocfl.ocfl.factory.OcflFactory
 * @see org.objectspace.gocfl.ocfl.object.OcflObject
 * @see org.objectspace.gocfl.ocfl.storageroot.StorageRoot
 */
package org.objectspace.gocfl.ocfl;
