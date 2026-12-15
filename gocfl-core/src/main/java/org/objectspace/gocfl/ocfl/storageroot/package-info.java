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
 * Domain model and public interfaces for Oxford Common File Layout (OCFL) Storage Roots.
 * <p>
 * A storage root is the root directory containing OCFL conformance declarations
 * (such as {@code 0=ocfl_1.1}), specification documents, root extensions (in the {@code extensions/} directory),
 * storage hierarchy layout definitions (such as {@code ocfl_layout.json}), and the directory tree of OCFL objects.
 *
 * <h2>Key Interfaces &amp; Concepts</h2>
 * <ul>
 *   <li>{@link org.objectspace.gocfl.ocfl.storageroot.StorageRoot}: Root interface for interacting with and traversing an OCFL storage root.</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.storageroot.StorageRootInitializer}: Bootstraps fresh storage root hierarchies and writes Namaste markers.</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.storageroot.StorageRootLoader}: Detects root version conformance and loads active root extensions.</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.storageroot.StorageRootFactory}: Version-aware abstract factory for storage root components.</li>
 * </ul>
 *
 * @see <a href="https://ocfl.io/1.1/spec/#storage-root">OCFL 1.1 Storage Root Specification</a>
 * @see <a href="https://ocfl.io/1.0/spec/#storage-root">OCFL 1.0 Storage Root Specification</a>
 */
package org.objectspace.gocfl.ocfl.storageroot;
