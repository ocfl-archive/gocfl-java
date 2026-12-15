# OCFL Logger Package (`org.objectspace.gocfl.ocfl.logger`)

This package provides structured, OCFL-aware logging and validation tracking based on **SLF4J 2.0+ Fluent Logging API**, corresponding to Go's `pkg/ocfllogger`.

## Overview
- **`OcflLogger`**: Main interface providing structured contextual logging (`with`), OCFL specification versioning (`withVersion`), integrated validation error tracking (`validationError`), and standard SLF4J log methods.
- **`NopOcflLogger`**: No-op implementation that discards log statements while collecting validation errors into `ValidationStatus`.
- **`Slf4jOcflLogger`**: SLF4J 2.0+ implementation utilizing `addKeyValue` for key-value pair emissions.

For detailed documentation, Mermaid architecture diagrams, and sequence flows, refer to **[`docs/logger.md`](../../../../../../docs/logger.md)**.
