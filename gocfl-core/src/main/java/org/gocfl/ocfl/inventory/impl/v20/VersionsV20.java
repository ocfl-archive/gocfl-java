package org.gocfl.ocfl.inventory.impl.v20;

import com.fasterxml.jackson.annotation.JsonCreator;
import org.gocfl.ocfl.inventory.Version;
import org.gocfl.ocfl.inventory.VersionNumber;
import org.gocfl.ocfl.inventory.impl.AbstractVersions;

import java.io.Serial;
import java.util.Map;

/**
 * OCFL 2.0 Versions collection.
 */
public class VersionsV20 extends AbstractVersions {

    @Serial
    private static final long serialVersionUID = 1L;

    public VersionsV20() {
        super();
    }

    @JsonCreator
    public VersionsV20(Map<String, Version> map) {
        super(map);
    }

    @Override
    public Version newVersion(String message, String userName, String userAddress) {
        VersionNumber nextVn;
        Version prevVersion = null;

        if (versionMap.isEmpty()) {
            nextVn = VersionNumber.V1;
        } else {
            VersionNumber latest = versionMap.lastKey();
            nextVn = latest.nextVersion();
            prevVersion = versionMap.get(latest);
        }

        Version newVer = new VersionV20(nextVn);
        if (message != null) {
            newVer.setMessage(message);
        }
        if (userName != null || userAddress != null) {
            newVer.withUser(userName != null ? userName : "", userAddress != null ? userAddress : "");
        }
        if (prevVersion != null && prevVersion.getState() != null) {
            newVer.getState().copyFrom(prevVersion.getState());
        }

        versionMap.put(nextVn, newVer);
        return newVer;
    }
}
