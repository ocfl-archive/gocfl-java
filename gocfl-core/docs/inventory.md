# OCFL Inventory Package (`org.objectspace.gocfl.ocfl.inventory`)

The **`org.objectspace.gocfl.ocfl.inventory`** package provides a complete, modern, and type-safe Java implementation of the **OCFL Inventory (`inventory.json`)** according to the Oxford Common File Layout (OCFL) specifications (OCFL 1.0 and 1.1, with prepared draft stubs for 2.0).

---

## Architecture & Package Structure

```mermaid
graph TD
    subgraph API [org.objectspace.gocfl.ocfl.inventory - Public API]
        INV[Inventory]
        VERS[Versions]
        VER[Version]
        MAN[Manifest]
        ST[State]
        FIX[Fixity]
        USR[User]
        FACT[InventoryFactory]
    end

    subgraph IMPL [org.objectspace.gocfl.ocfl.inventory.impl - Base Classes]
        AINV[AbstractInventory]
        AVERS[AbstractVersions]
        AVER[AbstractVersion]
        AMAN[AbstractManifest]
        AST[AbstractState]
        AFIX[AbstractFixity]
        AUSR[AbstractUser]
        DFACT[DefaultInventoryFactory]
    end

    subgraph V10 [org.objectspace.gocfl.ocfl.inventory.impl.v10 - OCFL 1.0]
        INV10[InventoryV10]
        VER10[VersionV10]
        FACT10[InventoryFactoryV10]
    end

    subgraph V11 [org.objectspace.gocfl.ocfl.inventory.impl.v11 - OCFL 1.1]
        INV11[InventoryV11]
        VER11[VersionV11]
        FACT11[InventoryFactoryV11]
    end

    subgraph V20 [org.objectspace.gocfl.ocfl.inventory.impl.v20 - OCFL 2.0]
        INV20[InventoryV20]
        VER20[VersionV20]
        FACT20[InventoryFactoryV20]
    end

    INV --> AINV
    AINV --> INV10
    AINV --> INV11
    AINV --> INV20

    VER --> AVER
    AVER --> VER10
    AVER --> VER11
    AVER --> VER20

    FACT --> DFACT
    FACT --> FACT10
    FACT --> FACT11
    FACT --> FACT20
```

---

## Class Hierarchy Diagram

```mermaid
classDiagram
    class Inventory {
        <<interface>>
        +getId() String
        +getType() String
        +getSpec() InventorySpec
        +getOcflVersion() OcflVersion
        +getDigestAlgorithm() DigestAlgorithm
        +getHead() VersionNumber
        +getContentDirectory() String
        +getManifest() Manifest
        +getVersions() Versions
        +getFixity() Fixity
        +validate() ValidationStatus
        +calculateInventoryDigest() String
        +addFile(String logicalPath, String physicalPath, String digest) boolean
        +iterateStateFiles(StateFileCallback callback)
        +create(String id, OcflVersion version, DigestAlgorithm algorithm)$ Inventory
        +fromJson(String json)$ Inventory
    }

    class AbstractInventory {
        <<abstract>>
        #String id
        #String type
        #DigestAlgorithm digestAlgorithm
        #VersionNumber head
        #String contentDirectory
        #Manifest manifest
        #Versions versions
        #Fixity fixity
    }

    class InventoryV10 {
        +InventoryV10()
        +InventoryV10(String id, DigestAlgorithm digestAlgorithm)
    }

    class InventoryV11 {
        +InventoryV11()
        +InventoryV11(String id, DigestAlgorithm digestAlgorithm)
    }

    class InventoryV20 {
        +InventoryV20()
        +InventoryV20(String id, DigestAlgorithm digestAlgorithm)
    }

    class InventoryFactory {
        <<interface>>
        +getOcflVersion() OcflVersion
        +newInventory() Inventory
        +newInventory(String id, DigestAlgorithm digestAlgorithm) Inventory
        +newVersions() Versions
        +newVersion() Version
        +newState() State
        +newUser(String name, String address) User
        +newManifest() Manifest
        +newFixity() Fixity
        +forVersion(OcflVersion version)$ InventoryFactory
    }

    Inventory <|.. AbstractInventory
    AbstractInventory <|-- InventoryV10
    AbstractInventory <|-- InventoryV11
    AbstractInventory <|-- InventoryV20
    InventoryFactory <|.. DefaultInventoryFactory
```

---

## Key Features

1. **Clean Separation of API and Implementation**:
   - `org.objectspace.gocfl.ocfl.inventory`: Public interfaces and domain types.
   - `org.objectspace.gocfl.ocfl.inventory.impl`: Common abstract base classes encapsulating standard algorithms.
   - `org.objectspace.gocfl.ocfl.inventory.impl.v10`: OCFL 1.0 specific implementations.
   - `org.objectspace.gocfl.ocfl.inventory.impl.v11`: OCFL 1.1 specific implementations (default).
   - `org.objectspace.gocfl.ocfl.inventory.impl.v20`: OCFL 2.0 prepared draft implementations.

2. **Polymorphic Jackson Deserialization**:
   Jackson automatically deserializes `inventory.json` into `InventoryV10`, `InventoryV11`, or `InventoryV20` based on the `"type"` field:
   ```java
   Inventory inv = Inventory.fromJson(jsonString);
   ```

3. **Pattern Matching with Java 21**:
   ```java
   String info = switch (inv) {
       case InventoryV10 v10 -> "OCFL 1.0 object: " + v10.getId();
       case InventoryV11 v11 -> "OCFL 1.1 object: " + v11.getId();
       case InventoryV20 v20 -> "OCFL 2.0 object: " + v20.getId();
       default -> "Unknown version";
   };
   ```

4. **Version-Specific Component Creation with `InventoryFactory`**:
   ```java
   InventoryFactory factory = InventoryFactory.forVersion(OcflVersion.V1_0);
   Inventory inv = factory.newInventory("urn:example:obj1", DigestAlgorithm.SHA512);
   ```

---

## Usage Examples

### 1. Creating and Modifying an Inventory Programmatically

```java
import org.objectspace.gocfl.ocfl.inventory.*;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

// Create a new OCFL 1.1 inventory
Inventory inv = Inventory.create("https://example.org/objects/obj-123", OcflVersion.V1_1, DigestAlgorithm.SHA512);

// Add a new version
inv.newVersion("Initial commit", "Alice Smith", "mailto:alice@example.org");

// Add files
String digest = "1a873f7ee602d253faa48a3fb64dde4202194611264f5f33541daaec4400a808c2100b90cda575c1f1a8b0465fa1f8d8c8c4336decd6845d26fbb904060937ea";
inv.addFile("documents/report.pdf", inv.buildManifestName("documents/report.pdf"), digest);

// Validate
ValidationStatus status = inv.validate();
if (status.isValid()) {
    System.out.println("Inventory is valid!");
}
```

### 2. Serializing & Generating Sidecar Checksum

```java
// Serialize to JSON
String json = inv.asJson();

// Calculate sidecar SHA-512 digest
String sidecarDigest = inv.calculateSidecarDigest();

// Write sidecar file (inventory.json.sha512)
inv.writeSidecar(Path.of("/path/to/storage/object-root"));
```

---

## References
- [OCFL 1.0 Specification](https://ocfl.io/1.0/spec/#inventory)
- [OCFL 1.1 Specification](https://ocfl.io/1.1/spec/#inventory)
- [OCFL Validation Documentation](validation.md)
- [OCFL Version Documentation](version.md)
