/**
 * Domain model and public interfaces for Oxford Common File Layout (OCFL) Storage Roots.
 * <p>
 * A storage root is the root directory containing OCFL conformance declarations
 * (such as {@code 0=ocfl_1.1}), specification documents, root extensions (in the {@code extensions/} directory),
 * storage hierarchy layout definitions (such as {@code ocfl_layout.json}), and the directory tree of OCFL objects.
 *
 * <h2>Key Interfaces &amp; Concepts</h2>
 * <ul>
 *   <li>{@link org.gocfl.ocfl.storageroot.StorageRoot}: Root interface for interacting with and traversing an OCFL storage root.</li>
 *   <li>{@link org.gocfl.ocfl.storageroot.StorageRootInitializer}: Bootstraps fresh storage root hierarchies and writes Namaste markers.</li>
 *   <li>{@link org.gocfl.ocfl.storageroot.StorageRootLoader}: Detects root version conformance and loads active root extensions.</li>
 *   <li>{@link org.gocfl.ocfl.storageroot.StorageRootFactory}: Version-aware abstract factory for storage root components.</li>
 * </ul>
 *
 * @see <a href="https://ocfl.io/1.1/spec/#storage-root">OCFL 1.1 Storage Root Specification</a>
 * @see <a href="https://ocfl.io/1.0/spec/#storage-root">OCFL 1.0 Storage Root Specification</a>
 */
package org.gocfl.ocfl.storageroot;
