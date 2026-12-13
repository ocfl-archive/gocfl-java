/**
 * High-level orchestration facade and main entry point for the Oxford Common File Layout (OCFL) library.
 * <p>
 * The {@link org.gocfl.ocfl.Ocfl} class provides unified, high-level convenience methods for:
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
 * @see org.gocfl.ocfl.Ocfl
 * @see org.gocfl.ocfl.factory.OcflFactory
 * @see org.gocfl.ocfl.object.OcflObject
 * @see org.gocfl.ocfl.storageroot.StorageRoot
 */
package org.gocfl.ocfl;
