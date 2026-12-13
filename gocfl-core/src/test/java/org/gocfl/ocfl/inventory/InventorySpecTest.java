package org.gocfl.ocfl.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.gocfl.ocfl.version.OcflVersion;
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
