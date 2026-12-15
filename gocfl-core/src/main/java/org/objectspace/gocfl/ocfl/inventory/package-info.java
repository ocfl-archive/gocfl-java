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
 * Public domain model and contracts for OCFL Object Inventories ({@code inventory.json}).
 * <p>
 * This package provides interfaces, value objects, and factories representing the
 * structural components of an OCFL Object Inventory as defined in the Oxford Common File System
 * specifications (OCFL 1.0, 1.1, and 2.0).
 *
 * <h2>Key Interfaces &amp; Concepts</h2>
 * <ul>
 *   <li>{@link org.objectspace.gocfl.ocfl.inventory.Inventory}: Root contract for the inventory document.</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.inventory.Manifest}: Mapping from cryptographic digests to physical file paths.</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.inventory.State}: Mapping from cryptographic digests to logical file paths in a specific version.</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.inventory.Version}: Metadata, commit message, user information, and state for a single version.</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.inventory.Versions}: Chronological collection of versions (e.g. {@code v1}, {@code v2}).</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.inventory.Fixity}: Optional secondary checksum block for bit preservation and verification.</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.inventory.User}: Author or committer information (name and mailto/URI address).</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm}: Cryptographic hash algorithms (SHA-512, SHA-256, etc.).</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.inventory.VersionNumber}: Immutable representation of OCFL version numbers (e.g. {@code v1}, {@code v0002}).</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.inventory.InventoryFactory}: Factory interface for version-specific component instantiation.</li>
 * </ul>
 *
 * @see <a href="https://ocfl.io/1.1/spec/#inventory">OCFL 1.1 Inventory Specification</a>
 * @see <a href="https://ocfl.io/1.0/spec/#inventory">OCFL 1.0 Inventory Specification</a>
 */
package org.objectspace.gocfl.ocfl.inventory;
