package org.gocfl.ocfl.extension;

/**
 * Interface for extensions that indicate initial object precedence (the {@code initial} extension).
 */
public interface InitialExtension extends Extension {

    /**
     * Returns the name of the functional extension to be applied first.
     *
     * @return functional extension name
     */
    String getExtension();

    /**
     * Sets the name of the functional extension to be applied first.
     *
     * @param ext functional extension name
     */
    void setExtension(String ext);
}
