/*
 * Copyright 2026 University Library Basel
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.objectspace.gocfl.utils.checksum;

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
