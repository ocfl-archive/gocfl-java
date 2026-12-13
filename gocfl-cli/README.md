# gocfl-cli

Command line interface for `gocfl-java` built with [Picocli](https://picocli.info/) and Java 21+.

---

## Overview

`gocfl-cli` provides a terminal client for creating, modifying, extracting, and validating Oxford Common File Layout (OCFL) repositories, storage roots, and objects.

- **Picocli 4.x Architecture:** Type-safe commands, subcommands, ANSI color output, and automatic `--help` and `--version` generation.
- **TOML Configuration Parity:** Reads embedded `default.toml` and merges standard or custom `gocfl.toml` files with identical syntax to Go `gocfl`.
- **Java 21+ & NIO.2 Native:** Integrates seamlessly with virtual threads and NIO.2 filesystem providers.
- **Full OCFL Specification Support:** Compatible with OCFL 1.0 and 1.1 (with prepared experimental fragments for 2.0).

---

## Building and Running

### Build JAR

```bash
# Build the entire multi-module project including gocfl-cli
./mvnw clean package
```

### Run with Maven Wrapper

```bash
./mvnw -pl gocfl-cli compile exec:java -Dexec.args="init /path/to/my-storage-root"
```

### Run Executable JAR

```bash
java -jar gocfl-cli/target/gocfl-cli-1.0.0-SNAPSHOT.jar init /path/to/my-storage-root
```

---

## Commands

| Command | Description | Status |
| :--- | :--- | :--- |
| **`init`** | Initializes an empty OCFL storage root (`0=ocfl_1.x`) | ✅ Available |
| **`add`** | Adds a new object to an existing OCFL storage root (`v1`) | ✅ Available |
| **`initconfig`** | Initializes user configuration and extracts extension templates | ✅ Available |
| **`create`** | Initializes an OCFL storage root and creates the initial object version | ⏳ Planned |
| **`update`** | Commits a new version to an existing OCFL object (`v2`, `v3`, ...) | ⏳ Planned |
| **`validate`** | Validates an OCFL storage root or object against the specification | ⏳ Planned |
| **`extract`** | Exports an object version or metadata to a target folder | ⏳ Planned |
| **`stat`** | Displays structured inventory and version details | ⏳ Planned |

---

## Detailed Documentation

For full command documentation, option breakdowns, architecture, and sequence diagrams, see:
📖 [**CLI Architecture & Reference Guide**](docs/cli.md)
