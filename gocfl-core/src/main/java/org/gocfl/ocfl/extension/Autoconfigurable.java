package org.gocfl.ocfl.extension;

import org.gocfl.ocfl.logger.OcflLogger;

import java.io.IOException;
import java.util.Map;

/**
 * Optional interface for extensions supporting automated configuration based on host environment probing.
 */
public interface Autoconfigurable {

    /**
     * Probes the environment and returns autoconfigured key-value parameters.
     *
     * @param logger OCFL logger
     * @return autoconfigured parameters map
     * @throws IOException if autoconfiguration fails
     */
    Map<String, String> autoconfig(OcflLogger logger) throws IOException;
}
