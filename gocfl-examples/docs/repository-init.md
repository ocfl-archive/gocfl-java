# Repository Initialization Example (`RepositoryInitExample`)

Demonstrates how to initialize or load an **OCFL Repository** using the high-level `OcflRepository` facade in `gocfl-java`.

---

## Overview

The `OcflRepository` interface provides an ergonomic, object-centric abstraction layer on top of an OCFL Storage Root. Instead of manually resolving object paths, creating version writers, calculating sidecars, or coordinating concurrency, `OcflRepository` handles storage layout extensions, thread-safe object locking, cache indices, and specification compliance automatically.

```mermaid
graph TD
    subgraph "Application Layer"
        Client["Java Application / Service"]
    end

    subgraph "gocfl High-Level Repository Facade"
        Repo["OcflRepository (DefaultOcflRepository)"]
        Builder["OcflRepository.Builder"]
        Lock["ObjectLock (InMemory / Custom)"]
        Cache["InventoryCache (Optional)"]
    end

    subgraph "gocfl Low-Level Core"
        SR["StorageRoot (OCFL v1.1)"]
        Layout["Storage Layout Extension (e.g. Flat-Direct, Pairtree)"]
        FS["ReadOnlyFileSystem / WritableFileSystem (filesystem-java)"]
    end

    Client -->|init / load| Builder
    Builder -->|constructs| Repo
    Repo --> Lock
    Repo --> Cache
    Repo --> SR
    SR --> Layout
    SR --> FS
```

---

## Key Features Demonstrated

1. **Repository Creation**: Creating a new OCFL storage root with Namaste conformance (`0=ocfl_1.1`) via `Ocfl.createRepository(...)`.
2. **Repository Loading via Builder**: Opening an existing repository using `OcflRepository.builder()`.
3. **Configuration Options**:
   - `withDefaultVersion(OcflVersion.V1_1)`: Sets default version for newly created objects.
   - `withDefaultDigestAlgorithm(DigestAlgorithm.SHA512)`: Configures the cryptographic manifest hash algorithm.
   - `upgradeObjectsOnWrite(true)`: Automatically upgrades legacy objects to the latest OCFL spec version on subsequent commits.
4. **Repository Validation**: Running `repository.validateRepository()` to verify storage root conformance and layout integrity.

---

## Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer / CLI
    participant Ex as RepositoryInitExample
    participant Facade as Ocfl / OcflRepository
    participant Builder as OcflRepository.Builder
    participant Repo as DefaultOcflRepository
    participant Root as StorageRoot

    Dev->>Ex: run -path ./my-repository
    Ex->>Facade: Ocfl.createRepository(path, V1_1, SHA512)
    Facade->>Root: initStorageRoot(path, V1_1, SHA512)
    Root-->>Facade: StorageRoot (0=ocfl_1.1)
    Facade->>Builder: withStorageRoot(root)
    Builder->>Repo: new DefaultOcflRepository(...)
    Repo-->>Ex: OcflRepository instance
    Ex->>Repo: validateRepository()
    Repo-->>Ex: ValidationStatus (isValid: true)
    Ex->>Dev: Print configuration summary & validation status
```

---

## Java Code Walkthrough

```java
package org.objectspace.gocfl.examples.repository;

import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.nio.file.Files;
import java.nio.file.Path;

public class RepositoryInitExample {

    public static void main(String[] args) throws Exception {
        Path repositoryPath = Path.of("./my-repository").toAbsolutePath().normalize();
        OcflVersion version = OcflVersion.V1_1;
        DigestAlgorithm digestAlgorithm = DigestAlgorithm.SHA512;

        OcflRepository repository;
        if (Files.exists(repositoryPath) && Files.exists(repositoryPath.resolve("0=ocfl_1.1"))) {
            // Load existing repository via builder
            repository = OcflRepository.builder()
                    .withPath(repositoryPath)
                    .withDefaultVersion(version)
                    .withDefaultDigestAlgorithm(digestAlgorithm)
                    .upgradeObjectsOnWrite(true)
                    .build();
        } else {
            // Initialize new repository
            repository = Ocfl.createRepository(repositoryPath, version, digestAlgorithm);
        }

        try (repository) {
            StorageRoot storageRoot = repository.getStorageRoot();
            System.out.println("Storage Root Path  : " + repositoryPath);
            System.out.println("OCFL Specification : " + storageRoot.getVersion().getVersion());
            System.out.println("Object Count       : " + repository.listObjectIds().size());

            // Validate repository storage root conformance
            ValidationStatus status = repository.validateRepository();
            System.out.println("Is Valid           : " + status.isValid());
        }
    }
}
```

---

## Running the Example

### Command

```powershell
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.repository.RepositoryInitExample" `
    -Dexec.args="-path ./my-repository -version 1.1 -digest sha512"
```

### CLI Parameters

| Flag | Default | Description |
|---|---|---|
| `-path <path>` | *(Required)* | Target directory for the OCFL repository storage root. |
| `-version <v>` | `1.1` | OCFL specification version (`1.0` or `1.1`). |
| `-digest <alg>` | `sha512` | Manifest digest algorithm (`sha512` or `sha256`). |
