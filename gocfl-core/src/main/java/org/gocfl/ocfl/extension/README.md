# OCFL Extension Framework (`org.gocfl.ocfl.extension`)

This package provides the core interfaces, configuration models, hook definitions, and management logic for OCFL extensions.

## Package Architecture

- **`org.gocfl.ocfl.extension`**: Core interfaces (`Extension`, `InitialExtension`, `ExtensionManager`, `ExtensionFactory`, `ExternalParam`, `Autoconfigurable`, `InitializableConfig`).
- **`org.gocfl.ocfl.extension.config`**: Jackson-serializable configuration models (`BaseExtensionConfig`, `InitialConfig`, `ManagerConfig`).
- **`org.gocfl.ocfl.extension.hook`**: Specialized hook interfaces for path translation, content areas, metadata extraction, fixity digests, and lifecycle events.
- **`org.gocfl.ocfl.extension.impl`**: Core factory implementations (`DefaultExtensionFactory`).
- **`org.gocfl.extensions.initial`**: Implementation of the `initial` extension (`InitialExtensionImpl`).
- **`org.gocfl.extensions.manager`**: Implementation of the `NNNN-gocfl-extension-manager` extension (`GocflExtensionManager`).
- **`org.gocfl.ocfl.extension.io`**: Modern virtual file system abstraction (`ExtensionFileSystem`) supporting NIO `Path`, `FileSystem`, in-memory virtual systems, Readers, Writers, and Streams.

For full architectural documentation, Mermaid diagrams, and code examples, see [**`docs/extension.md`**](../../../../../../docs/extension.md).
