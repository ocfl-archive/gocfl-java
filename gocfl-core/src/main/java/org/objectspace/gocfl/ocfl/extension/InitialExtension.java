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
package org.objectspace.gocfl.ocfl.extension;

/**
 * Interface for extensions that indicate initial object precedence (the {@code initial} extension).
 */
public interface InitialExtension extends Extension {

    /**
     * Returns the name of the functional extension to be applied first.
     *
     * @return functional extension name
     */
    String getExtension();

    /**
     * Sets the name of the functional extension to be applied first.
     *
     * @param ext functional extension name
     */
    void setExtension(String ext);
}
