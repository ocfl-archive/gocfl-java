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

package org.objectspace.gocfl.ocfl.metadata;

import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.Version;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/**
 * Immutable metadata record describing the state and location of an OCFL object in storage.
 *
 * @param objectId         unique object identifier
 * @param headVersion      current HEAD version number (e.g. {@code v1}, {@code v2})
 * @param ocflVersion      OCFL specification version (e.g. {@code 1.0}, {@code 1.1})
 * @param inventoryDigest  cryptographic digest of the root {@code inventory.json}
 * @param digestAlgorithm  digest algorithm used by the object
 * @param lastModified     timestamp when this object version was committed
 * @param storagePath      relative path of the object root within the storage root
 */
public record ObjectMetadata(
        String objectId,
        VersionNumber headVersion,
        OcflVersion ocflVersion,
        String inventoryDigest,
        DigestAlgorithm digestAlgorithm,
        Instant lastModified,
        String storagePath
) implements Serializable {

    public ObjectMetadata {
        Objects.requireNonNull(objectId, "objectId must not be null");
        Objects.requireNonNull(headVersion, "headVersion must not be null");
        Objects.requireNonNull(ocflVersion, "ocflVersion must not be null");
        Objects.requireNonNull(digestAlgorithm, "digestAlgorithm must not be null");
        lastModified = lastModified != null ? lastModified : Instant.now();
        storagePath = storagePath != null ? storagePath : "";
        inventoryDigest = inventoryDigest != null ? inventoryDigest : "";
    }

    /**
     * Extracts an {@link ObjectMetadata} record from an active {@link Inventory} and storage path.
     *
     * @param inventory   parsed inventory
     * @param ocflVersion OCFL specification version
     * @param storagePath relative storage path
     * @return populated ObjectMetadata record
     */
    public static ObjectMetadata fromInventory(Inventory inventory, OcflVersion ocflVersion, String storagePath) {
        Objects.requireNonNull(inventory, "inventory must not be null");
        VersionNumber head = inventory.getHead() != null ? inventory.getHead() : VersionNumber.of(1);
        DigestAlgorithm algorithm = inventory.getDigestAlgorithm() != null ? inventory.getDigestAlgorithm() : DigestAlgorithm.SHA512;
        OcflVersion specVersion = ocflVersion != null ? ocflVersion : OcflVersion.V1_1;

        Instant lastMod = Instant.now();
        if (inventory.getVersions() != null && inventory.getVersions().hasVersion(head)) {
            Version headVer = inventory.getVersions().getVersion(head);
            if (headVer.getCreated() != null) {
                lastMod = headVer.getCreated().toInstant();
            }
        }

        String sidecarDigest = "";
        try {
            sidecarDigest = inventory.calculateSidecarDigest();
        } catch (Exception ignored) {
        }

        return new ObjectMetadata(
                inventory.getId(),
                head,
                specVersion,
                sidecarDigest,
                algorithm,
                lastMod,
                storagePath
        );
    }
}
