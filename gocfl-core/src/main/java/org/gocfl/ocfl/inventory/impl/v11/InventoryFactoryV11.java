package org.gocfl.ocfl.inventory.impl.v11;

import org.gocfl.ocfl.inventory.DigestAlgorithm;
import org.gocfl.ocfl.inventory.InventoryFactory;
import org.gocfl.ocfl.inventory.VersionNumber;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * Factory for creating OCFL 1.1 inventory components.
 */
public class InventoryFactoryV11 implements InventoryFactory {

    public static final InventoryFactoryV11 INSTANCE = new InventoryFactoryV11();

    @Override
    public OcflVersion getOcflVersion() {
        return OcflVersion.V1_1;
    }

    @Override
    public InventoryV11 newInventory() {
        return new InventoryV11();
    }

    @Override
    public InventoryV11 newInventory(String id, DigestAlgorithm digestAlgorithm) {
        return new InventoryV11(id, digestAlgorithm);
    }

    @Override
    public VersionsV11 newVersions() {
        return new VersionsV11();
    }

    @Override
    public VersionV11 newVersion() {
        return new VersionV11();
    }

    @Override
    public VersionV11 newVersion(VersionNumber versionNumber) {
        return new VersionV11(versionNumber);
    }

    @Override
    public StateV11 newState() {
        return new StateV11();
    }

    @Override
    public UserV11 newUser(String name, String address) {
        return new UserV11(name, address);
    }

    @Override
    public ManifestV11 newManifest() {
        return new ManifestV11();
    }

    @Override
    public FixityV11 newFixity() {
        return new FixityV11();
    }
}
