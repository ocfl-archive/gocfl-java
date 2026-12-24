# Test Documentation

This directory contains technical documentation and reports for the testing architecture, integration test suites, and comparative cross-implementation benchmarks of `gocfl-java`.

## Documents

* **[Comparative Testing Report (`comparative-testing.md`)](comparative-testing.md)**:
  Detailed report on the interoperability, mutual validation, and multi-version cross-lifecycle comparative tests between:
  - **`gocfl`** (Go reference implementation)
  - **`gocfl-java`** (Java 21+ port & CLI)
  - **`OCFL/ocfl-java`** (Official OCFL Java reference library, version 2.2.2)

* **[Core Integration Tests Architecture (`../../gocfl-core/docs/integration_tests.md`)](../../gocfl-core/docs/integration_tests.md)**:
  Architecture and specifications for internal `gocfl-core` integration test suites covering lifecycle deduplication, storage root discovery, multi-hash fixity streaming, virtual filesystems (`MemoryFileSystem`), and fault injection sabotage tests.
