/**
 * Concurrent fan-out stream dispatcher for Java 21+.
 * <p>
 * Provides high-throughput stream duplication to multiple asynchronous {@link org.gocfl.utils.concurrentwriter.WriterRunner}
 * consumers backed by virtual threads and non-blocking pipes.
 */
package org.gocfl.utils.concurrentwriter;
