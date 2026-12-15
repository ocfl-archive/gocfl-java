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
 * Common abstract base implementations and default factories for OCFL Inventory components.
 * <p>
 * Classes in this package encapsulate reusable data manipulation, validation, JSON serialization,
 * and checksum logic shared across all OCFL specifications. Version-specific implementations
 * extend these base classes in subpackages (e.g. {@code v10}, {@code v11}, {@code v20}).
 */
package org.objectspace.gocfl.ocfl.inventory.impl;
