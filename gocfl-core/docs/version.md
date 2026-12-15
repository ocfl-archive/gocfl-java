# OCFL Version Package (`org.objectspace.gocfl.ocfl.version`)

The `org.objectspace.gocfl.ocfl.version` package manages supported versions of the **Oxford Common File Layout (OCFL)** specification. It is a modern, type-safe Java port of `pkg/ocfl/version` from [`gocfl`](https://github.com/ocfl-archive/gocfl).

---

## Architecture Overview

```mermaid
classDiagram
    class OcflVersion {
        <<enumeration>>
        +V1_0
        +V1_1
        +V2_0
        +DEFAULT
        +getVersion() String
        +getFloat() double
        +getStorageRootNamasteFileName() String
        +getObjectRootNamasteFileName() String
        +getSpec() Optional~String~
        +isLessThan(OcflVersion) boolean
        +isGreaterThan(OcflVersion) boolean
        +isAtLeast(OcflVersion) boolean
        +compareTo(OcflVersion) int
        +from(String)$ OcflVersion
        +find(String)$ Optional~OcflVersion~
        +extractFromStorageRootNamaste(String)$ Optional~OcflVersion~
        +extractFromObjectNamaste(String)$ Optional~OcflVersion~
        +isValidVersion(String)$ boolean
        +less(OcflVersion, OcflVersion)$ boolean
    }
```

---

## Supported Versions & Constants

| Enum Constant | Alias | Version String | Float Value | Specification Resource | Description |
|---|---|---|---|---|---|
| `OcflVersion.V1_0` | `V10` | `"1.0"` | `1.0` | `ocfl_spec_1.0.md` | OCFL Specification 1.0 |
| `OcflVersion.V1_1` | `V11` | `"1.1"` | `1.1` | `ocfl_spec_1.1.md` | OCFL Specification 1.1 |
| `OcflVersion.V2_0` | - | `"2.0"` | `2.0` | *(None)* | Prepared draft stub for future OCFL 2.0 (not yet officially released) |
| `OcflVersion.DEFAULT` | - | `"1.1"` | `1.1` | `ocfl_spec_1.1.md` | Default version for new OCFL objects |

---

## Namaste File Resolution Workflow

In OCFL, storage roots and object roots are identified by `0=...` Namaste declaration files.

```mermaid
flowchart TD
    A[Inspect File in Root Directory] --> B{Matches Namaste Pattern?}
    B -- "0=ocfl_1.1" --> C[Extract Storage Root Version: OcflVersion.V1_1]
    B -- "0=ocfl_object_1.1" --> D[Extract Object Root Version: OcflVersion.V1_1]
    B -- "0=ocfl_1.0" --> E[Extract Storage Root Version: OcflVersion.V1_0]
    B -- "0=ocfl_object_1.0" --> F[Extract Object Root Version: OcflVersion.V1_0]
    B -- Unrecognized / Invalid --> G[Return Optional.empty]
```

---

## Key Features

1. **Type-Safe Enum Representation**: Eliminates string-based version comparisons and potential typos.
2. **Flexible Parsing & Lookup**: Accepts canonical strings (`"1.0"`, `"1.1"`), prefixes (`"v1.0"`, `"v1.1"`), and Namaste strings (`"ocfl_1.1"`).
3. **Comparison Logic**: Comprehensive comparison helpers (`isLessThan`, `isGreaterThan`, `isAtLeast`, `compareTo`, `less`).
4. **Embedded Specifications**: Full Markdown texts of original OCFL 1.0 and 1.1 specifications packaged as classpath resources.
5. **Namaste Utilities**: Generation and regex-based extraction of Namaste declaration filenames for storage and object roots.

---

## Usage Examples

### 1. Version Parsing and Validation

```java
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import java.util.Optional;

// Check validity
boolean isValid = OcflVersion.isValidVersion("1.1"); // true
boolean isInvalid = OcflVersion.isValidVersion("0.9"); // false

// Parse strictly (throws IllegalArgumentException on failure)
OcflVersion version = OcflVersion.from("1.1");
System.out.println(version.getVersion()); // "1.1"
System.out.println(version.getFloat());   // 1.1

// Safe lookup with Optional
Optional<OcflVersion> opt = OcflVersion.find("v1.0");
opt.ifPresent(v -> System.out.println("Found version: " + v));
```

### 2. Version Comparisons

```java
OcflVersion v10 = OcflVersion.V1_0;
OcflVersion v11 = OcflVersion.V1_1;

if (v10.isLessThan(v11)) {
    System.out.println("OCFL 1.0 is older than 1.1");
}

if (v11.isAtLeast(OcflVersion.V1_0)) {
    System.out.println("OCFL 1.1 meets the minimum requirement of 1.0");
}

// Static Go-compatible helper
boolean isLess = OcflVersion.less(v10, v11); // true
```

### 3. Namaste Declaration Files

```java
// Generating Namaste filenames
String storageRootFile = OcflVersion.V1_1.getStorageRootNamasteFileName(); // "0=ocfl_1.1"
String objectRootFile = OcflVersion.V1_1.getObjectRootNamasteFileName();   // "0=ocfl_object_1.1"

// Extracting version from existing files
Optional<OcflVersion> storageVer = OcflVersion.extractFromStorageRootNamaste("0=ocfl_1.1");
storageVer.ifPresent(v -> System.out.println("Storage Root: " + v));

Optional<OcflVersion> objectVer = OcflVersion.extractFromObjectNamaste("0=ocfl_object_1.0");
objectVer.ifPresent(v -> System.out.println("Object Root: " + v));
```

### 4. Accessing Embedded OCFL Specifications

```java
// Access via enum instance
Optional<String> specText = OcflVersion.V1_1.getSpec();
specText.ifPresent(content -> {
    System.out.println("OCFL 1.1 Spec length: " + content.length() + " chars");
});

// Access via static constants
String spec10 = OcflVersion.OCFL_SPEC_1_0;
String spec11 = OcflVersion.OCFL_SPEC_1_1;
```
