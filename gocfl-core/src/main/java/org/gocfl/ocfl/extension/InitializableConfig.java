package org.gocfl.ocfl.extension;

import org.gocfl.ocfl.logger.OcflLogger;

import java.io.IOException;
import java.util.Map;

/**
 * Optional interface for extensions supporting generation of default configuration templates or scripts.
 */
public interface InitializableConfig {

    /**
     * Initializes default configuration templates or scripts in the target directory.
     *
     * @param scriptFolder target script directory
     * @param logger       OCFL logger
     * @return generated parameters map
     * @throws IOException if initialization fails
     */
    Map<String, String> initConfig(String scriptFolder, OcflLogger logger) throws IOException;
}
