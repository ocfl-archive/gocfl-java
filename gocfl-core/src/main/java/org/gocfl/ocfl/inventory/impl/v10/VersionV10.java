package org.gocfl.ocfl.inventory.impl.v10;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.gocfl.ocfl.inventory.State;
import org.gocfl.ocfl.inventory.User;
import org.gocfl.ocfl.inventory.VersionNumber;
import org.gocfl.ocfl.inventory.impl.AbstractVersion;

import java.io.Serial;
import java.time.OffsetDateTime;

/**
 * OCFL 1.0 Version entry.
 */
public class VersionV10 extends AbstractVersion {

    @Serial
    private static final long serialVersionUID = 1L;

    public VersionV10() {
        super();
        this.user = new UserV10();
        this.state = new StateV10();
    }

    public VersionV10(VersionNumber versionNumber) {
        super(versionNumber);
        this.user = new UserV10();
        this.state = new StateV10();
    }

    @JsonCreator
    public VersionV10(
            @JsonProperty("created") OffsetDateTime created,
            @JsonProperty("message") String message,
            @JsonProperty("user") User user,
            @JsonProperty("state") State state) {
        super(created, message, user != null ? user : new UserV10(), state != null ? state : new StateV10());
    }
}
