package org.gocfl.ocfl.inventory.impl.v10;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.gocfl.ocfl.inventory.impl.AbstractUser;

import java.io.Serial;

/**
 * OCFL 1.0 User metadata.
 */
public class UserV10 extends AbstractUser {

    @Serial
    private static final long serialVersionUID = 1L;

    public UserV10() {
        super();
    }

    @JsonCreator
    public UserV10(@JsonProperty("name") String name, @JsonProperty("address") String address) {
        super(name, address);
    }
}
