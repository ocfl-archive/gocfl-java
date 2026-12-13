package org.gocfl.ocfl.inventory.impl.v20;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.gocfl.ocfl.inventory.State;
import org.gocfl.ocfl.inventory.User;
import org.gocfl.ocfl.inventory.VersionNumber;
import org.gocfl.ocfl.inventory.impl.AbstractVersion;

import java.io.Serial;
import java.time.OffsetDateTime;

/**
 * OCFL 2.0 Version entry.
 */
public class VersionV20 extends AbstractVersion {

    @Serial
    private static final long serialVersionUID = 1L;

    public VersionV20() {
        super();
        this.user = new UserV20();
        this.state = new StateV20();
    }

    public VersionV20(VersionNumber versionNumber) {
        super(versionNumber);
        this.user = new UserV20();
        this.state = new StateV20();
    }

    @JsonCreator
    public VersionV20(
            @JsonProperty("created") OffsetDateTime created,
            @JsonProperty("message") String message,
            @JsonProperty("user") User user,
            @JsonProperty("state") State state) {
        super(created, message, user != null ? user : new UserV20(), state != null ? state : new StateV20());
    }
}
