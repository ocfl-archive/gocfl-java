# gocfl-java

A modern, type-safe Java port of the [`gocfl`](https://github.com/ocfl-archive/gocfl) library for the **Oxford Common File Layout (OCFL)** specification.

Built for **Java 21+** (compatible with Java 25), `gocfl-java` delivers idiomatic, performant, and reliable OCFL primitives and validation tools.

---

## Architecture & Module Structure

```mermaid
graph TD
    A[org.gocfl] --> B[org.gocfl.ocfl.version]
    A --> C[org.gocfl.ocfl.validation]
    
    subgraph Versioning
        B --> B1[OcflVersion Enum]
        B --> B2[Embedded Specs 1.0 & 1.1]
        B --> B3[Namaste Detection & Generation]
    end
    
    subgraph Validation
        C --> C1[ErrorCode E000-E112 / W000-W016]
        C --> C2[ValidationError]
        C --> C3[ValidationErrors Catalog]
        C --> C4[ValidationStatus / Status Collector]
        C3 -.->|Loads| C5[(JSON Resources 1.0 & 1.1)]
    end

    C2 -->|References| B1
```

---

## Packages & Detailed Documentation

| Package | Description | Documentation |
|---|---|---|
| **`org.gocfl.ocfl.version`** | OCFL version management (`1.0`, `1.1`, `2.0`), Namaste filename generation/extraction, version comparisons, and embedded specifications. | [**docs/version.md**](docs/version.md) |
| **`org.gocfl.ocfl.validation`** | OCFL validation error & warning codes (`E000`–`E112`, `W000`–`W016`), immutable error instances, dynamic JSON error catalogs, and status collectors. | [**docs/validation.md**](docs/validation.md) |

---

## Quick Start

### 1. Working with OCFL Versions

```java
import org.gocfl.ocfl.version.OcflVersion;

// Parse or look up OCFL version
OcflVersion version = OcflVersion.from("1.1");

// Compare versions
if (version.isAtLeast(OcflVersion.V1_0)) {
    System.out.println("Meets OCFL 1.0 minimum");
}

// Generate Namaste declaration file names
String namaste = version.getStorageRootNamasteFileName(); // "0=ocfl_1.1"

// Access official specification text
String spec11 = OcflVersion.OCFL_SPEC_1_1;
```

For full details, see the [OCFL Version Documentation](docs/version.md).

### 2. Validating and Reporting Issues

```java
import org.gocfl.ocfl.validation.*;
import org.gocfl.ocfl.version.OcflVersion;

// Instantiate and enrich a validation error
ValidationError error = ValidationErrors.getValidationError(OcflVersion.V1_1, ErrorCode.E001)
        .appendContext("object root")
        .appendDescription("unexpected file found: %s", "corrupt.tmp");

// Collect validation status
ValidationStatus status = ValidationStatus.newStatus();
status.add(error);
status.compact();

if (!status.isValid()) {
    System.err.println("Validation failed with " + status.getErrors().size() + " errors.");
    status.getErrors().forEach(e -> System.err.println(e.getMessage()));
}
```

For full details, see the [OCFL Validation Documentation](docs/validation.md).

---

## Original OCFL Specifications

The repository bundles the official OCFL Markdown specifications:
- `src/main/resources/org/gocfl/ocfl/version/ocfl_spec_1.0.md`
- `src/main/resources/org/gocfl/ocfl/version/ocfl_spec_1.1.md`

They are accessible programmatically via `OcflVersion.OCFL_SPEC_1_0`, `OcflVersion.OCFL_SPEC_1_1`, or `OcflVersion.getSpec()`.

---

## Build and Test

### Requirements
- **Java 21** or newer (Java 25 compatible)
- Maven 3.9+ (or use the provided Maven Wrapper `mvnw` / `mvnw.cmd`)

### Running Tests
```powershell
.\mvnw.cmd clean test
```

### Packaging JAR
```powershell
.\mvnw.cmd clean package
```
