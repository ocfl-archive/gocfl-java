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
 * Unified factory architecture for Oxford Common File Layout (OCFL) objects and storage roots.
 * <p>
 * The factory package aggregates component-level sub-factories (for objects, inventories,
 * storage roots, and extensions) into cohesive, version-aware, and configurable unified factories:
 * <ul>
 *   <li>{@link org.objectspace.gocfl.ocfl.factory.FactoryObject}: Unified factory aggregating {@code ObjectFactory}
 *       and {@code InventoryFactory} with version and extension context.</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.factory.FactoryStorageRoot}: Unified factory aggregating {@code StorageRootFactory}
 *       with version and extension context.</li>
 *   <li>{@link org.objectspace.gocfl.ocfl.factory.OcflFactory}: Central entry point and facade for instantiating
 *       unified factories across OCFL specification versions.</li>
 * </ul>
 *
 * @see org.objectspace.gocfl.ocfl.factory.OcflFactory
 * @see org.objectspace.gocfl.ocfl.factory.FactoryObject
 * @see org.objectspace.gocfl.ocfl.factory.FactoryStorageRoot
 */
package org.objectspace.gocfl.ocfl.factory;
