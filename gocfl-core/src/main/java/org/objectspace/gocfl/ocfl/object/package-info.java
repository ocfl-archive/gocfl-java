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
 * Domain model, lifecycle interfaces, and operations for OCFL Objects.
 * <p>
 * An OCFL Object is a self-contained digital preservation container structured according
 * to the Oxford Common File Layout specifications. It includes:
 * <ul>
 *   <li>An object root conformance declaration (e.g. {@code 0=ocfl_object_1.1})</li>
 *   <li>An {@code inventory.json} document and its cryptographic sidecar file (e.g. {@code inventory.json.sha512})</li>
 *   <li>Chronologically sequenced version directories (e.g. {@code v1/}, {@code v2/})</li>
 *   <li>Payload content directories within each version (e.g. {@code v1/content/})</li>
 *   <li>Optional object-level extensions stored in {@code extensions/}</li>
 * </ul>
 *
 * <h2>Key Interfaces &amp; Concepts</h2>
 * <ul>
 *   <li>{@link org.objectspace.gocfl.ocfl.object.OcflObject}: Central abstraction representing an OCFL Object.</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.object.Initializer}: Bootstraps a new object root and conformance marker.</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.object.Loader}: Reads an existing object from storage and initializes its inventory and extensions.</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.object.Validator}: Validates object structure, version chains, digest integrity, and fixities.</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.object.Extractor}: Exports version snapshots, individual files, and structured metadata.</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.object.VersionWriter}: Stages file additions, modifications, renames, and deletions for new versions.</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.object.VersionFsMap}: Resolves virtual filesystems for specific version folders.</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.object.ObjectFactory}: Version-aware abstract factory for object components.</li>
 * </ul>
 *
 * @see <a href="https://ocfl.io/1.1/spec/#object-spec">OCFL 1.1 Object Specification</a>
 * @see <a href="https://ocfl.io/1.0/spec/#object-spec">OCFL 1.0 Object Specification</a>
 */
package org.objectspace.gocfl.ocfl.object;
