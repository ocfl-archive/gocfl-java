package org.gocfl.utils.concurrentwriter;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

/**
 * Character-stream adapter for {@link ConcurrentOutputStream}.
 * <p>
 * Translates incoming character writes into UTF-8 bytes and multiplexes them across
 * background {@link WriterRunner} instances and direct outputs.
 */
public class ConcurrentWriter extends Writer implements AutoCloseable {

    private final ConcurrentOutputStream concurrentOutputStream;
    private final Writer delegate;

    /**
     * Constructs a ConcurrentWriter over a {@link ConcurrentOutputStream} using UTF-8 charset.
     *
     * @param concurrentOutputStream the underlying concurrent output stream
     */
    public ConcurrentWriter(ConcurrentOutputStream concurrentOutputStream) {
        this(concurrentOutputStream, StandardCharsets.UTF_8);
    }

    /**
     * Constructs a ConcurrentWriter with a specific character encoding.
     *
     * @param concurrentOutputStream the underlying concurrent output stream
     * @param charset                character set
     */
    public ConcurrentWriter(ConcurrentOutputStream concurrentOutputStream, Charset charset) {
        this.concurrentOutputStream = Objects.requireNonNull(concurrentOutputStream, "concurrentOutputStream must not be null");
        this.delegate = new BufferedWriter(new OutputStreamWriter(concurrentOutputStream, charset != null ? charset : StandardCharsets.UTF_8));
    }

    @Override
    public void write(char[] cbuf, int off, int len) throws IOException {
        delegate.write(cbuf, off, len);
    }

    @Override
    public void flush() throws IOException {
        delegate.flush();
    }

    @Override
    public void close() throws IOException {
        delegate.flush();
        concurrentOutputStream.close();
    }

    /**
     * Returns the underlying {@link ConcurrentOutputStream}.
     *
     * @return concurrent output stream
     */
    public ConcurrentOutputStream getConcurrentOutputStream() {
        return concurrentOutputStream;
    }

    /**
     * Creates a new ConcurrentWriter from runners.
     *
     * @param runners stream runners
     * @return initialized ConcurrentWriter
     * @throws IOException if initialization fails
     */
    public static ConcurrentWriter of(List<WriterRunner> runners) throws IOException {
        return new ConcurrentWriter(ConcurrentOutputStream.of(runners));
    }
}
