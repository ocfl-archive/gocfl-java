package org.gocfl.utils.checksum;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Custom {@link MessageDigest} implementation that tracks the total number of bytes
 * streamed through it, producing the decimal byte count string as its digest.
 */
public class SizeDigest extends MessageDigest implements Cloneable {

    private final AtomicLong count = new AtomicLong(0);

    /**
     * Constructs a new SizeDigest instance.
     */
    public SizeDigest() {
        super("SIZE");
    }

    @Override
    protected void engineUpdate(byte input) {
        count.incrementAndGet();
    }

    @Override
    protected void engineUpdate(byte[] input, int offset, int len) {
        if (len > 0) {
            count.addAndGet(len);
        }
    }

    @Override
    protected byte[] engineDigest() {
        byte[] result = String.valueOf(count.get()).getBytes(StandardCharsets.UTF_8);
        engineReset();
        return result;
    }

    @Override
    protected void engineReset() {
        count.set(0);
    }

    /**
     * Returns the current total byte count without resetting the digest.
     *
     * @return current byte count
     */
    public long getCount() {
        return count.get();
    }
}
