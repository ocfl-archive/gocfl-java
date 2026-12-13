# gocfl-java

A modern, type-safe Java port of the [`gocfl`](https://github.com/ocfl-archive/gocfl) library for the **Oxford Common File Layout (OCFL)** specification.

Built for **Java 21+** (compatible with Java 25), `gocfl-java` delivers idiomatic, performant, and reliable OCFL primitives and validation tools.

---

## Architecture & Module Structure

```mermaid
graph TD
    A[org.gocfl] --> B[org.gocfl.ocfl.version]
    A --> C[org.gocfl.ocfl.validation]
    A --> D[org.gocfl.ocfl.inventory]
    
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

    subgraph Inventory
        D --> D1[Inventory Root Document]
        D --> D2[Versions & Version]
        D --> D3[State & Manifest Maps]
        D --> D4[Fixity Block]
        D --> D5[VersionNumber & DigestAlgorithm]
        D --> D6[Metadata & Obfuscation]
    end

    D --> B1
    D --> C4
    C2 -->|References| B1
```

---

## Packages & Detailed Documentation

| Package | Description | Documentation |
|---|---|---|
| **`org.gocfl.ocfl.version`** | OCFL version management (`1.0`, `1.1`, `2.0`), Namaste filename generation/extraction, version comparisons, and embedded specifications. | [**docs/version.md**](docs/version.md) |
| **`org.gocfl.ocfl.validation`** | OCFL validation error & warning codes (`E000`–`E112`, `W000`–`W016`), immutable error instances, dynamic JSON error catalogs, and status collectors. | [**docs/validation.md**](docs/validation.md) |
| **`org.gocfl.ocfl.inventory`** | OCFL Inventory (`inventory.json`) representation, Version history, Manifest, State, Fixity blocks, cryptographic digests, and metadata obfuscation. | [**docs/inventory.md**](docs/inventory.md) |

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

### 3. Creating and Managing OCFL Inventories

```java
import org.gocfl.ocfl.inventory.*;
import org.gocfl.ocfl.version.OcflVersion;

// Create an Inventory
Inventory inventory = Inventory.create("urn:uuid:6c3104e1-722a-4318-97ec-54f3c72d6215", OcflVersion.V1_1, DigestAlgorithm.SHA512);

// Add initial version
VersionNumber v1 = inventory.getVersions().newVersion(
        "Initial dataset upload",
        "Dr. Jane Doe",
        "mailto:jane.doe@university.edu"
);

// Register a file
String digest = "1a873f7ee602d253faa48a3fb64dde4202194611264f5f33541daaec4400a808c2100b90cda575c1f1a8b0465fa1f8d8c8c4336decd6845d26fbb904060937ea";
inventory.addFile(
        List.of("data/results.csv"),
        inventory.buildManifestName("data/results.csv"),
        Map.of(DigestAlgorithm.SHA512, digest)
);

// Validate and serialize to JSON
ValidationStatus invStatus = inventory.validate();
if (invStatus.isValid()) {
    String json = inventory.toFormattedJson();
    String sidecarDigest = inventory.calculateInventoryDigest();
}
```

For full details, see the [OCFL Inventory Documentation](docs/inventory.md).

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
