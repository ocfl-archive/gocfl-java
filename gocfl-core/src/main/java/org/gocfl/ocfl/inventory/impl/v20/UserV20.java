package org.gocfl.ocfl.inventory.impl.v20;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.gocfl.ocfl.inventory.impl.AbstractUser;

import java.io.Serial;

/**
 * OCFL 2.0 User metadata.
 */
public class UserV20 extends AbstractUser {

    @Serial
    private static final long serialVersionUID = 1L;

    public UserV20() {
        super();
    }

    @JsonCreator
    public UserV20(@JsonProperty("name") String name, @JsonProperty("address") String address) {
        super(name, address);
    }
}
