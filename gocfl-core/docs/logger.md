# OCFL Logger (`org.objectspace.gocfl.ocfl.logger`)

The `org.objectspace.gocfl.ocfl.logger` package provides a structured, OCFL-aware logging and validation error tracking system for Java. It is directly modeled after Go's `pkg/ocfllogger` and built on modern Java's **SLF4J 2.0+ Fluent Logging API**.

---

### Architecture & Components

```mermaid
graph TD
    subgraph "org.objectspace.gocfl.ocfl.logger"
        OL["«interface»<br/>OcflLogger"]
        NOP["NopOcflLogger<br/>(Discards logs, tracks validation)"]
        IMPL["Slf4jOcflLogger<br/>(Structured SLF4J 2.0 Fluent API)"]
        
        OL --> NOP
        OL --> IMPL
    end

    subgraph "External & Core Integration"
        VS["ValidationStatus<br/>(org.objectspace.gocfl.ocfl.validation)"]
        OV["OcflVersion<br/>(org.objectspace.gocfl.ocfl.version)"]
        SLF["SLF4J 2.0+ Logger<br/>(org.slf4j.Logger)"]
    end

    IMPL --> VS
    IMPL --> OV
    IMPL --> SLF
    NOP --> VS
    NOP --> OV
```

---

### Key Features

1. **Structured Context Logging:** Fluent attachment of key-value attributes (`with("objectId", "...")`, `with("version", "v1")`). Attributes are emitted as structured key-value pairs (`addKeyValue`) in SLF4J 2.0 backends (such as Logback with JSON layouts).
2. **OCFL Specification Version Tracking:** Every logger instance carries a reference to an `OcflVersion` (`V1_0`, `V1_1`, or `V2_0`), which can be updated immutably via `withVersion(...)`.
3. **Integrated Validation Tracking:** Calling `validationError(...)` records the error in a shared, thread-safe `ValidationStatus` collector **and** logs the issue at the appropriate log level (`WARN` for warnings, `ERROR` for errors) with official specification details looked up automatically.
4. **No-Op Logger (`NopOcflLogger`):** Discards log output while still recording validation errors in `ValidationStatus`, ideal for high-throughput batch operations, CLI tools, and unit testing.

---

### Validation Logging Flow

```mermaid
sequenceDiagram
    autonumber
    participant App as Application / Object Validator
    participant Logger as OcflLogger (Slf4jOcflLogger)
    participant Reg as ValidationErrors Registry
    participant Status as ValidationStatus
    participant SLF as SLF4J 2.0 Backend

    App->>Logger: validationError(ErrorCode.E001, "Missing file: %s", "inventory.json")
    Logger->>Reg: getValidationError(version, E001)
    Reg-->>Logger: ValidationError (template with spec description)
    Logger->>Status: add(validationErrorWithContext)
    Logger->>SLF: atError().addKeyValue("validationErrorCode", "E001").log(...)
    SLF-->>Logger: Log emitted
    Logger-->>App: OcflLogger instance
```

---

### Code Examples

#### 1. Creating and Using a Contextual Logger

```java
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationError;

// Instantiate an OCFL logger for a class with an OCFL specification version
OcflLogger logger = OcflLogger.getLogger(MyValidator.class, OcflVersion.V1_1)
                              .with("objectId", "urn:example:object-42")
                              .with("storageRoot", "/data/ocfl-root");

// Standard structured logging
logger.info("Starting validation for object snapshot");

// Report a validation error: automatically looks up official spec message and records into ValidationStatus
logger.validationError(ErrorCode.E001, "Inventory missing in object root: %s", "inventory.json");

// Check validation outcome
if (!logger.isValid()) {
    for (ValidationError error : logger.getValidationErrors()) {
        System.err.println(error.getMessage());
    }
}
```

#### 2. Using `NopOcflLogger` in Tests

```java
// Create a no-op logger that collects validation issues without console/file logging overhead
OcflLogger testLogger = OcflLogger.nop(OcflVersion.V1_1);

inventory.validate(testLogger);

if (!testLogger.isValid()) {
    List<ValidationError> errors = testLogger.getValidationErrors();
    // assertions...
}
```
