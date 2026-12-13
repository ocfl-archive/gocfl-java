package org.gocfl.ocfl.inventory.impl.v10;

import com.fasterxml.jackson.annotation.JsonCreator;
import org.gocfl.ocfl.inventory.Version;
import org.gocfl.ocfl.inventory.VersionNumber;
import org.gocfl.ocfl.inventory.impl.AbstractVersions;

import java.io.Serial;
import java.util.Map;

/**
 * OCFL 1.0 Versions collection.
 */
public class VersionsV10 extends AbstractVersions {

    @Serial
    private static final long serialVersionUID = 1L;

    public VersionsV10() {
        super();
    }

    @JsonCreator
    public VersionsV10(Map<String, Version> map) {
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

        Version newVer = new VersionV10(nextVn);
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
