# OCFL Validation Package (`org.objectspace.gocfl.ocfl.validation`)

The `org.objectspace.gocfl.ocfl.validation` package provides data structures, error catalogs, and status collectors for OCFL specification errors (`E000`–`E112`) and warnings (`W000`–`W016`). It is a modern, type-safe Java port of `pkg/ocfl/validation` from [`gocfl`](https://github.com/ocfl-archive/gocfl).

---

## Architecture Overview

```mermaid
classDiagram
    class ErrorCode {
        <<enumeration>>
        +E000 ... E112
        +W000 ... W016
        +isError() boolean
        +isWarning() boolean
        +from(String)$ ErrorCode
        +find(String)$ Optional~ErrorCode~
    }

    class ValidationError {
        -ErrorCode code
        -String description
        -String ref
        -String description2
        -String context
        -OcflVersion version
        +getCode() ErrorCode
        +getDescription() String
        +getRef() String
        +getDescription2() String
        +getContext() String
        +getVersion() OcflVersion
        +appendContext(String, Object...) ValidationError
        +appendDescription(String, Object...) ValidationError
        +getMessage() String
    }

    class ValidationErrors {
        <<catalog>>
        +getValidationError(OcflVersion, ErrorCode)$ ValidationError
        +isError(ErrorCode)$ boolean
        +isWarning(ErrorCode)$ boolean
    }

    class ValidationStatus {
        -List~ValidationError~ errors
        +add(ValidationError)
        +compact()
        +isValid() boolean
        +getErrors() List~ValidationError~
        +getWarnings() List~ValidationError~
        +getAll() List~ValidationError~
        +newStatus()$ ValidationStatus
    }

    class Status {
        <<alias>>
    }

    ValidationStatus <|-- Status
    ValidationErrors ..> ValidationError : loads & instantiates
    ValidationError o-- ErrorCode
    ValidationStatus o-- ValidationError
```

---

## Validation Lifecycle & Data Flow

```mermaid
flowchart TD
    A[OCFL Object / Storage Root Scan] -->|Rule Violation Detected| B[Lookup ErrorCode in ValidationErrors Catalog]
    B -->|Returns Base Instance| C[ValidationError]
    C -->|Enrich with context & dynamic details| D[appendContext & appendDescription]
    D -->|Accumulate Issue| E[ValidationStatus.add]
    E -->|Validation Completed| F[ValidationStatus.compact]
    F --> G{status.isValid?}
    G -- true --> H["Object is Valid (0 Errors, Warnings Allowed)"]
    G -- false --> I["Validation Failed (Errors Present)"]
    I --> J[Log / Inspect ValidationError.getMessage]
```

---

## Key Components

### 1. `ErrorCode`
A comprehensive enum mapping all official OCFL specification error codes (`E000`–`E112`) and warning codes (`W000`–`W016`):
- `isError()`: Returns `true` if the code starts with `E`.
- `isWarning()`: Returns `true` if the code starts with `W`.
- `from(String)` / `find(String)`: Safe lookup and parsing supporting raw codes (e.g., `"E001"`, `"W002"`).

### 2. `ValidationError`
An immutable value class representing an instance of an error or warning:
- **Specification Data**: Code, standard specification description, official reference URL, and target OCFL version.
- **Dynamic Context**: Context path/component (e.g. `"storage root"`, `"object root"`) and supplementary description (e.g., specific violating filenames).
- **Fluency**: Immutable mutation methods `appendContext(...)` and `appendDescription(...)` return updated instances.
- **Message Formatting**: `getMessage()` produces standardized strings containing code, context, official description, URL reference, and dynamic details.

### 3. `ValidationErrors` (Catalog)
Dynamic catalog that loads specification definitions and error mappings at runtime from embedded JSON resources:
- `validation_errors_1.0.json`: Definitions and backward mappings for OCFL 1.0 (e.g. mapping `E104` to `E001`).
- `validation_errors_1.1.json`: Definitions and mappings for OCFL 1.1.
- `ValidationErrors.getValidationError(version, code)`: Factory method retrieving pre-populated `ValidationError` instances.

### 4. `ValidationStatus` (and alias `Status`)
Thread-safe collector for errors and warnings during validation runs:
- `add(ValidationError)`: Thread-safe addition.
- `compact()`: Deduplicates errors and sorts them with storage-root issues prioritized.
- `isValid()`: Returns `true` when there are zero errors (warnings do not invalidate the status).
- `getErrors()` / `getWarnings()` / `getAll()`: Filtered collections.

---

## Usage Examples

### 1. Creating and Enriching Validation Errors

```java
import org.objectspace.gocfl.ocfl.validation.*;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

// Retrieve standard error from catalog for OCFL 1.1
ValidationError err = ValidationErrors.getValidationError(OcflVersion.V1_1, ErrorCode.E001)
        .appendContext("object root")
        .appendDescription("found unexpected file: %s", "temp.txt");

System.out.println(err.getMessage());
// Output: Error #E001 [object root] ‘The OCFL Object Root must not contain...’ (https://ocfl.io/1.1/spec/validation-codes.html#E001) [found unexpected file: temp.txt]
```

### 2. Collecting and Evaluating Validation Status

```java
import org.objectspace.gocfl.ocfl.validation.*;

// Create a new status collector
ValidationStatus status = ValidationStatus.newStatus();

// Add errors and warnings
status.add(err);
status.add(ValidationErrors.getValidationError(OcflVersion.V1_1, ErrorCode.W001)
        .appendContext("inventory")
        .appendDescription("missing recommended fixity block"));

// Deduplicate and prioritize
status.compact();

// Check overall validity
if (!status.isValid()) {
    System.err.println("Validation failed with " + status.getErrors().size() + " errors:");
    for (ValidationError error : status.getErrors()) {
        System.err.println("  - " + error.getMessage());
    }
}

// Inspect warnings separately
if (!status.getWarnings().isEmpty()) {
    System.out.println("Encountered " + status.getWarnings().size() + " warnings:");
    for (ValidationError warning : status.getWarnings()) {
        System.out.println("  - " + warning.getMessage());
    }
}
```

### 3. Version-Specific Mappings

```java
// E104 is defined in OCFL 1.1; in OCFL 1.0 it maps back to E001
ValidationError err10 = ValidationErrors.getValidationError(OcflVersion.V1_0, ErrorCode.E104);
System.out.println(err10.getCode()); // ErrorCode.E001 (mapped for 1.0)

ValidationError err11 = ValidationErrors.getValidationError(OcflVersion.V1_1, ErrorCode.E104);
System.out.println(err11.getCode()); // ErrorCode.E104 (native in 1.1)
```
