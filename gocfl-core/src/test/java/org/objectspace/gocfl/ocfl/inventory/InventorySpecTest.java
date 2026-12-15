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
package org.objectspace.gocfl.ocfl.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

@DisplayName("InventorySpec Tests")
public class InventorySpecTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    @DisplayName("Should resolve spec URLs from versions and URLs")
    public void testResolution() {
        assertThat(InventorySpec.fromVersion(OcflVersion.V1_0)).isEqualTo(InventorySpec.SPEC_1_0);
        assertThat(InventorySpec.fromVersion(OcflVersion.V1_1)).isEqualTo(InventorySpec.SPEC_1_1);
        assertThat(InventorySpec.fromVersion(OcflVersion.V2_0)).isEqualTo(InventorySpec.SPEC_2_0);

        assertThat(InventorySpec.fromUrl("https://ocfl.io/1.0/spec/#inventory")).isEqualTo(InventorySpec.SPEC_1_0);
        assertThat(InventorySpec.fromUrl("https://ocfl.io/1.1/spec/#inventory")).isEqualTo(InventorySpec.SPEC_1_1);
        assertThat(InventorySpec.fromUrl("https://ocfl.io/2.0/spec/#inventory")).isEqualTo(InventorySpec.SPEC_2_0);

        assertThatThrownBy(() -> InventorySpec.fromUrl("https://invalid.url"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Should serialize and deserialize InventorySpec")
    public void testJsonRoundtrip() throws Exception {
        String json = mapper.writeValueAsString(InventorySpec.SPEC_1_1);
        assertThat(json).isEqualTo("\"https://ocfl.io/1.1/spec/#inventory\"");

        InventorySpec read = mapper.readValue("\"https://ocfl.io/1.1/spec/#inventory\"", InventorySpec.class);
        assertThat(read).isEqualTo(InventorySpec.SPEC_1_1);
    }
}
