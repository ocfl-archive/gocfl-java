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

package org.objectspace.gocfl.ocfl.cache;

import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;

import java.util.Optional;

/**
 * Stateless no-op implementation of {@link InventoryCache}.
 */
public final class NoOpInventoryCache implements InventoryCache {

    public static final NoOpInventoryCache INSTANCE = new NoOpInventoryCache();

    private NoOpInventoryCache() {
    }

    @Override
    public Optional<Inventory> get(String objectId) {
        return Optional.empty();
    }

    @Override
    public Optional<Inventory> get(String objectId, VersionNumber version) {
        return Optional.empty();
    }

    @Override
    public void put(Inventory inventory) {
        // No-op
    }

    @Override
    public void invalidate(String objectId) {
        // No-op
    }

    @Override
    public void invalidateAll() {
        // No-op
    }
}
