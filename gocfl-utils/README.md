# gocfl-utils

`gocfl-utils` provides high-throughput stream utilities and cryptographic checksum processing for `gocfl-java`.

## Included Packages

- **`org.objectspace.gocfl.utils.concurrentwriter`**: Concurrent fan-out stream dispatcher backed by Java 21 Virtual Threads and non-blocking circular pipes. (See [documentation](docs/concurrentwriter.md))
- **`org.objectspace.gocfl.utils.checksum`**: High-throughput concurrent multi-hash streaming calculation and constant-time verification. (See [documentation](docs/checksum.md))

## Documentation

- [ConcurrentWriter Documentation](docs/concurrentwriter.md)
- [Checksum Documentation](docs/checksum.md)
