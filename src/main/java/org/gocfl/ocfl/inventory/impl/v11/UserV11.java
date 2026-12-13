package org.gocfl.ocfl.inventory.impl.v11;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.gocfl.ocfl.inventory.impl.AbstractUser;

import java.io.Serial;

/**
 * OCFL 1.1 User metadata.
 */
public class UserV11 extends AbstractUser {

    @Serial
    private static final long serialVersionUID = 1L;

    public UserV11() {
        super();
    }

    @JsonCreator
    public UserV11(@JsonProperty("name") String name, @JsonProperty("address") String address) {
        super(name, address);
    }
}
