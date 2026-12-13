package org.gocfl.ocfl.inventory.impl.v11;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.gocfl.ocfl.inventory.State;
import org.gocfl.ocfl.inventory.User;
import org.gocfl.ocfl.inventory.VersionNumber;
import org.gocfl.ocfl.inventory.impl.AbstractVersion;

import java.io.Serial;
import java.time.OffsetDateTime;

/**
 * OCFL 1.1 Version entry.
 */
public class VersionV11 extends AbstractVersion {

    @Serial
    private static final long serialVersionUID = 1L;

    public VersionV11() {
        super();
        this.user = new UserV11();
        this.state = new StateV11();
    }

    public VersionV11(VersionNumber versionNumber) {
        super(versionNumber);
        this.user = new UserV11();
        this.state = new StateV11();
    }

    @JsonCreator
    public VersionV11(
            @JsonProperty("created") OffsetDateTime created,
            @JsonProperty("message") String message,
            @JsonProperty("user") User user,
            @JsonProperty("state") State state) {
        super(created, message, user != null ? user : new UserV11(), state != null ? state : new StateV11());
    }
}
