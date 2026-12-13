package org.gocfl.utils.checksum;

import java.io.OutputStream;

/**
 * An {@link OutputStream} that discards all bytes written to it, similar to {@code io.Discard} in Go.
 */
public class NullOutputStream extends OutputStream {

    public static final NullOutputStream INSTANCE = new NullOutputStream();

    @Override
    public void write(int b) {
        // Discard byte
    }

    @Override
    public void write(byte[] b, int off, int len) {
        // Discard byte array
    }

    @Override
    public void write(byte[] b) {
        // Discard byte array
    }
}
