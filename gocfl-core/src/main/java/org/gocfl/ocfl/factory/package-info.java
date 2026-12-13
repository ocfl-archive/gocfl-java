/**
 * Unified factory architecture for Oxford Common File Layout (OCFL) objects and storage roots.
 * <p>
 * The factory package aggregates component-level sub-factories (for objects, inventories,
 * storage roots, and extensions) into cohesive, version-aware, and configurable unified factories:
 * <ul>
 *   <li>{@link org.gocfl.ocfl.factory.FactoryObject}: Unified factory aggregating {@code ObjectFactory}
 *       and {@code InventoryFactory} with version and extension context.</li>
 *   <li>{@link org.gocfl.ocfl.factory.FactoryStorageRoot}: Unified factory aggregating {@code StorageRootFactory}
 *       with version and extension context.</li>
 *   <li>{@link org.gocfl.ocfl.factory.OcflFactory}: Central entry point and facade for instantiating
 *       unified factories across OCFL specification versions.</li>
 * </ul>
 *
 * @see org.gocfl.ocfl.factory.OcflFactory
 * @see org.gocfl.ocfl.factory.FactoryObject
 * @see org.gocfl.ocfl.factory.FactoryStorageRoot
 */
package org.gocfl.ocfl.factory;
