# OCFL Unified Factory Module (`org.objectspace.gocfl.ocfl.factory`)

The `org.objectspace.gocfl.ocfl.factory` package provides a **Unified Factory** architecture to instantiate all OCFL components (Objects, Inventories, Storage Roots, and Extensions) correctly according to specific OCFL specification versions (1.0 and 1.1, with prepared draft stubs for 2.0).

---

## 1. Architecture Overview

In the Oxford Common File Layout specification, component implementations differ depending on the OCFL version. The Unified Factory binds together:
- **`org.objectspace.gocfl.ocfl.object.ObjectFactory`**: Creates object loaders, initializers, validators, extractors, and version writers.
- **`org.objectspace.gocfl.ocfl.inventory.InventoryFactory`**: Creates inventories, versions, states, manifests, fixity blocks, and users.
- **`org.objectspace.gocfl.ocfl.storageroot.StorageRootFactory`**: Creates storage roots, loaders, and initializers.
- **`org.objectspace.gocfl.ocfl.extension.ExtensionFactory`**: Resolves and instantiates extension managers and plugins.

```mermaid
classDiagram
    class OcflFactory {
        +createObjectFactory(version) FactoryObject$
        +createStorageRootFactory(version) FactoryStorageRoot$
        +createObject(version) OcflObject$
        +createStorageRoot(version) StorageRoot$
    }

    class FactoryObject {
        <<interface>>
        +getVersion() OcflVersion
        +getSpec() InventorySpec
        +newObject() OcflObject
        +newLoader() Loader
        +newInitializer() Initializer
        +newValidator() Validator
        +newExtractor() Extractor
        +newVersionWriter() VersionWriter
        +newInventory() Inventory
        +withConfig(config) FactoryObject
        +copy() FactoryObject
    }

    class FactoryStorageRoot {
        <<interface>>
        +getVersion() OcflVersion
        +newStorageRoot() StorageRoot
        +newStorageRootLoader() StorageRootLoader
        +newStorageRootInitializer() StorageRootInitializer
        +withConfig(config) FactoryStorageRoot
        +copy() FactoryStorageRoot
    }

    class ObjectFactory {
        <<interface>>
    }

    class InventoryFactory {
        <<interface>>
    }

    class StorageRootFactory {
        <<interface>>
    }

    FactoryObject ..|> ObjectFactory
    FactoryObject ..|> InventoryFactory
    FactoryStorageRoot ..|> StorageRootFactory

    class AbstractFactoryObject {
        <<abstract>>
        #OcflVersion version
        #InventorySpec spec
        #ExtensionFactory extensionFactory
        #OcflLogger logger
        #Map config
    }

    class AbstractFactoryStorageRoot {
        <<abstract>>
        #OcflVersion version
        #ExtensionFactory extensionFactory
        #OcflLogger logger
        #Map config
    }

    AbstractFactoryObject ..|> FactoryObject
    AbstractFactoryStorageRoot ..|> FactoryStorageRoot

    AbstractFactoryObject <|-- FactoryObjectV10
    AbstractFactoryObject <|-- FactoryObjectV11
    AbstractFactoryObject <|-- FactoryObjectV20

    AbstractFactoryStorageRoot <|-- FactoryStorageRootV10
    AbstractFactoryStorageRoot <|-- FactoryStorageRootV11
    AbstractFactoryStorageRoot <|-- FactoryStorageRootV20

    OcflFactory ..> FactoryObject : creates
    OcflFactory ..> FactoryStorageRoot : creates
```

---

## 2. Factory Initialization & Component Lifecycle

```mermaid
sequenceDiagram
    autonumber
    actor Client
    participant Facade as OcflFactory
    participant Factory as FactoryObject (v1.1)
    participant Object as OcflObject (v1.1)
    participant Writer as VersionWriter

    Client->>Facade: createObjectFactory(OcflVersion.V1_1)
    Facade-->>Client: FactoryObject instance (v1.1)

    Client->>Factory: newObject()
    Factory-->>Client: OcflObject bound to factory

    Client->>Object: withWritePath(targetPath)
    Client->>Object: startUpdate("Initial commit", "Alice", "alice@example.org", false)
    Object->>Factory: newVersionWriter()
    Factory-->>Object: DefaultVersionWriter (configured with Logger & Extensions)
    Object-->>Client: VersionWriter

    Client->>Writer: addData(bytes, "data.txt", true, "", false, false)
    Client->>Writer: close() (Commit version & inventory sidecar)
```

---

## 3. Usage Examples

### 3.1 Creating Objects via Unified Factory

```java
import org.objectspace.gocfl.ocfl.factory.OcflFactory;
import org.objectspace.gocfl.ocfl.factory.FactoryObject;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

// 1. Instantiate factory for OCFL 1.1
FactoryObject factory = OcflFactory.createObjectFactory(OcflVersion.V1_1);

// 2. Create uninitialized object instance
OcflObject object = factory.newObject();

// 3. Create versioned inventory components
var inventory = factory.newInventory("ark:/12345/bcd987", DigestAlgorithm.SHA512);
var user = factory.newUser("Alice", "mailto:alice@example.org");
```

### 3.2 Configuring Storage Roots via Unified Factory

```java
import org.objectspace.gocfl.ocfl.factory.OcflFactory;
import org.objectspace.gocfl.ocfl.factory.FactoryStorageRoot;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

FactoryStorageRoot rootFactory = OcflFactory.createStorageRootFactory(OcflVersion.V1_1)
    .withConfig("storage.layout", "pairtree")
    .withLogger(myLogger);

StorageRoot storageRoot = rootFactory.newStorageRoot();
```

### 3.3 Direct Convenience Helpers

```java
// Instantiates an OCFL 1.1 Object directly
OcflObject defaultObj = OcflFactory.createObject();

// Instantiates an OCFL 1.0 Object directly
OcflObject v10Obj = OcflFactory.createObject(OcflVersion.V1_0);

// Instantiates an OCFL 1.1 Storage Root directly
StorageRoot storageRoot = OcflFactory.createStorageRoot();
```

---

## 4. Package Structure

```text
org.objectspace.gocfl.ocfl.factory
 ├── FactoryObject.java             (Unified object & inventory factory interface)
 ├── FactoryStorageRoot.java        (Unified storage root factory interface)
 ├── OcflFactory.java               (Central entry point and facade)
 ├── package-info.java
 └── impl
      ├── AbstractFactoryObject.java
      ├── AbstractFactoryStorageRoot.java
      ├── package-info.java
      ├── v10
      │    ├── FactoryObjectV10.java
      │    └── FactoryStorageRootV10.java
      ├── v11
      │    ├── FactoryObjectV11.java
      │    └── FactoryStorageRootV11.java
      └── v20
           ├── FactoryObjectV20.java
           └── FactoryStorageRootV20.java
```
