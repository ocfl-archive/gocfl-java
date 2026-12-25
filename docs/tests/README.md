# Test Documentation

This directory contains technical documentation and reports for the testing architecture, integration test suites, and comparative cross-implementation benchmarks of `gocfl-java`.

## Documents

* **[OCFL Fixture Test Report (`fixture-test-report.md`)](fixture-test-report.md)**:
  Live test report generated with `gocfl test https://github.com/OCFL/fixtures/archive/refs/heads/main.zip --report-md docs/tests/fixture-test-report.md` (156 fixtures across OCFL 1.0 and 1.1: 112 passed, 44 failed, 0 skipped — 100% of `good-objects` and `warn-objects` passing), including Windows/CRLF guidance and reproduction steps.

* **[Comparative Testing Report (`comparative-testing.md`)](comparative-testing.md)**:
  Detailed report on the interoperability, mutual validation, and multi-version cross-lifecycle comparative tests between:
  - **`gocfl`** (Go reference implementation)
  - **`gocfl-java`** (Java 21+ port & CLI)
  - **`OCFL/ocfl-java`** (Official OCFL Java reference library, version 2.2.2)

* **[Core Integration Tests Architecture (`../../gocfl-core/docs/integration_tests.md`)](../../gocfl-core/docs/integration_tests.md)**:
  Architecture and specifications for internal `gocfl-core` integration test suites covering lifecycle deduplication, storage root discovery, multi-hash fixity streaming, virtual filesystems (`MemoryFileSystem`), and fault injection sabotage tests.

## Running `gocfl-cli` Tests

```powershell
# Fast unit and VFS/CLI feature tests
.\mvnw.cmd -pl gocfl-cli test -Dtest=ConfigLoaderTest,CliPathResolverTest,NewCliFeaturesTest,UpdateCommandTest,ValidateCommandTest,VersionProviderTest

# Full OCFL fixture suite directly from GitHub ZIP (recommended on Windows)
.\gocfl-cli\run-cli.ps1 --log-level ERROR test https://github.com/OCFL/fixtures/archive/refs/heads/main.zip --report-md docs/tests/fixture-test-report.md
```
