# ConcurrentWriter (`org.objectspace.gocfl.utils.concurrentwriter`)

The `org.objectspace.gocfl.utils.concurrentwriter` module provides a high-throughput, concurrent fan-out stream dispatcher for Java 21+. It allows an incoming byte stream written via an `OutputStream` to be duplicated and processed in parallel across multiple background consumers (`WriterRunner` instances) via asynchronous, non-blocking virtual-thread-backed pipes, as well as passed directly and synchronously to zero or more direct `OutputStream` sinks.

---

## Architecture & Data Flow

```mermaid
flowchart TD
    subgraph Caller["Caller Application / Producer"]
        Input["Input Stream / Producer"] -->|"write(bytes)"| CW["ConcurrentOutputStream"]
    end

    subgraph DirectSinks["Synchronous Direct Destinations"]
        CW -->|"Direct write"| DW1["Target File OutputStream"]
        CW -->|"Direct write"| DW2["Network / S3 OutputStream"]
    end

    subgraph AsyncPipes["Asynchronous Virtual-Thread Pipes"]
        CW -->|"Pipe write"| PW1["PipedOutputStream 1"]
        CW -->|"Pipe write"| PW2["PipedOutputStream 2"]
        CW -->|"Pipe write"| PWN["PipedOutputStream N"]

        PW1 -.->|"PipedInputStream 1"| PR1["Virtual Thread Runner 1 (e.g. SHA-512)"]
        PW2 -.->|"PipedInputStream 2"| PR2["Virtual Thread Runner 2 (e.g. MD5)"]
        PWN -.->|"PipedInputStream N"| PRN["Virtual Thread Runner N (e.g. Ingestion Logger)"]
    end
```

---

## Lifecycle & Sequence

```mermaid
sequenceDiagram
    autonumber
    actor Producer as Producer / Caller
    participant CW as ConcurrentOutputStream
    participant Pipe as Piped Streams
    participant Runner as Virtual Thread Runners
    participant Direct as Direct Destination Streams

    Producer->>CW: ConcurrentOutputStream.of(runners, directOutputs)
    activate CW
    loop For each WriterRunner
        CW->>Pipe: Create PipedOutputStream & PipedInputStream (64 KB)
        CW->>Runner: Thread.ofVirtual().start(runner.run(pipeIn))
    end
    CW-->>Producer: Ready for streaming
    deactivate CW

    loop Streaming Data
        Producer->>CW: write(chunk)
        activate CW
        CW->>Direct: write(chunk)
        CW->>Pipe: write(chunk)
        Pipe->>Runner: Asynchronous read and processing
        deactivate CW
    end

    Producer->>CW: close()
    activate CW
    CW->>Pipe: close() (signals EOF / -1 to readers)
    Runner-->>CW: Futures join (all workers completed)
    CW->>Direct: flush()
    CW-->>Producer: Closed cleanly (or throws ConcurrentStreamException)
    deactivate CW
```

---

## Key Components

### 1. `WriterRunner`
Functional interface for asynchronous stream consumers:
```java
@FunctionalInterface
public interface WriterRunner {
    void run(InputStream input) throws Exception;
    default String getName() { return getClass().getSimpleName(); }
}
```

### 2. `ConcurrentOutputStream`
The central coordinator implementing `OutputStream` and `AutoCloseable`:
- **Virtual Threads**: Executes each runner in a lightweight Java 21 virtual thread.
- **Panic & Exception Resilience**: If a runner fails, its exception is captured and aggregated into `ConcurrentStreamException` without hanging the main thread.
- **High Throughput**: Utilizes 64 KB circular pipe buffers.

### 3. `GenericCopyRunner`
Standard runner that copies incoming stream data to an output destination:
```java
ByteArrayOutputStream dest = new ByteArrayOutputStream();
GenericCopyRunner runner = new GenericCopyRunner(dest, "backup-copy");
```

### 4. `ConcurrentWriter`
Character-stream adapter over `ConcurrentOutputStream` with configurable character encoding (defaults to UTF-8).

---

## Usage Example

```java
// 1. Define custom runners or copy targets
WriterRunner customLogger = WriterRunner.of("byte-counter", in -> {
    long count = 0;
    while (in.read() != -1) {
        count++;
    }
    System.out.println("Total bytes processed: " + count);
});

ByteArrayOutputStream fileBackup = new ByteArrayOutputStream();
GenericCopyRunner backupRunner = new GenericCopyRunner(fileBackup, "file-backup");

// 2. Initialize ConcurrentOutputStream with runners and a direct console sink
try (ConcurrentOutputStream cos = ConcurrentOutputStream.of(
        List.of(customLogger, backupRunner),
        System.out)) {

    // 3. Write data once - it is broadcast concurrently to all destinations
    cos.write("Hello OCFL Streaming World!".getBytes(StandardCharsets.UTF_8));
} // close() waits for all runners and ensures complete flush
```
