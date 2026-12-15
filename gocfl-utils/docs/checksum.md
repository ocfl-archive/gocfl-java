# Checksum (`org.objectspace.gocfl.utils.checksum`)

The `org.objectspace.gocfl.utils.checksum` module provides a high-throughput, concurrent, stream-oriented cryptographic digest calculation toolkit for Java 21+. It enables computing multiple cryptographic and structural hash digests (e.g. SHA-512, SHA-256, MD5, Blake2b, Size) simultaneously over a single data stream with minimal memory overhead and zero redundant I/O cycles.

---

## Architecture & Data Flow

```mermaid
flowchart TD
    Client["Client / Data Producer"] -->|"write(bytes)"| CW["ChecksumOutputStream"]

    subgraph FanOut["Concurrent Fan-Out Layer"]
        CW --> Multi["ConcurrentOutputStream Core"]
        Multi --> Pipe1["PipedOutputStream 1"]
        Multi --> Pipe2["PipedOutputStream 2"]
        Multi --> PipeN["PipedOutputStream N"]
        Multi --> DirectWriter["Direct OutputStream (e.g. File / S3)"]
    end

    subgraph Workers["Parallel Virtual Thread Workers"]
        Pipe1 -->|"PipedInputStream"| Runner1["WriterRunnerChecksum (SHA-512)"]
        Pipe2 -->|"PipedInputStream"| Runner2["WriterRunnerChecksum (SHA-256)"]
        PipeN -->|"PipedInputStream"| RunnerN["WriterRunnerChecksum (Blake2b)"]
    end

    subgraph Aggregation["Result Aggregation"]
        Runner1 -->|"Hex Digest"| DigestMap["getChecksums() Map of Digests"]
        Runner2 -->|"Hex Digest"| DigestMap
        RunnerN -->|"Hex Digest"| DigestMap
    end

    DirectWriter --> Storage["Target Storage Destination"]
```

---

## Supported Hash Algorithms

| Algorithm Identifier | Enum Value | Standard / Provider | Notes |
| :--- | :--- | :--- | :--- |
| `md5` | `DigestAlgorithm.MD5` | Standard JCA | Legacy digest |
| `sha1` | `DigestAlgorithm.SHA1` | Standard JCA | Legacy digest |
| `sha256` | `DigestAlgorithm.SHA256` | Standard JCA | OCFL recommended |
| `sha512` | `DigestAlgorithm.SHA512` | Standard JCA | OCFL recommended |
| `sha3-256` | `DigestAlgorithm.SHA3_256` | Standard JCA (Java 9+) | NIST FIPS 202 |
| `sha3-512` | `DigestAlgorithm.SHA3_512` | Standard JCA (Java 9+) | NIST FIPS 202 |
| `blake2b-512` | `DigestAlgorithm.BLAKE2B_512` | BouncyCastle | High-speed cryptographic hash |
| `blake2s-256` | `DigestAlgorithm.BLAKE2S_256` | BouncyCastle | High-speed cryptographic hash |
| `size` | `DigestAlgorithm.SIZE` | Built-in (`SizeDigest`) | Tracks stream byte length |

---

## API & Usage Examples

### 1. Concurrent Multi-Hash Streaming (`ChecksumOutputStream`)

Calculate multiple fixity digests in parallel while writing data to a destination file:

```java
List<DigestAlgorithm> algorithms = List.of(
        DigestAlgorithm.SHA512,
        DigestAlgorithm.SHA256,
        DigestAlgorithm.MD5,
        DigestAlgorithm.SIZE
);

FileOutputStream targetFile = new FileOutputStream("object-content.bin");

try (ChecksumOutputStream cos = ChecksumOutputStream.of(algorithms, targetFile)) {
    // Write data once - SHA-512, SHA-256, MD5, and size are computed concurrently in virtual threads
    cos.write(payloadBytes);
    cos.flush();
}

// Retrieve computed digests
Map<DigestAlgorithm, String> checksums = cos.getChecksums();
String sha512 = checksums.get(DigestAlgorithm.SHA512);
String size = checksums.get(DigestAlgorithm.SIZE);
```

---

### 2. Stream Copy with Multi-Checksum (`ChecksumHelper.copy`)

```java
InputStream source = Files.newInputStream(Path.of("source.dat"));
OutputStream destination = Files.newOutputStream(Path.of("backup.dat"));

Map<DigestAlgorithm, String> digests = ChecksumHelper.copy(
        List.of(DigestAlgorithm.SHA512, DigestAlgorithm.SHA256),
        source,
        destination
);
```

---

### 3. Constant-Time Verification (`ChecksumHelper.verify`)

Uses `MessageDigest.isEqual` to prevent side-channel timing attacks:

```java
InputStream stream = Files.newInputStream(Path.of("file.tar"));
boolean matches = ChecksumHelper.verify(
        stream,
        DigestAlgorithm.SHA512,
        "07e547d9586f6a73f73fbac0435ed76951218fb7d0c8d788a309d785436bbb642e93a252a954f23912547d1e8a3b5ed6e1bfd7097821233fa0538f3db854fee6"
);
```

---

### 4. Custom Algorithm Registration

```java
DigestRegistry.register("my-custom-hash", () -> new MyCustomMessageDigest());
```
