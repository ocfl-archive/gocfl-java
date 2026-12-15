# Object Metadata & Manifest Example (`ObjectMetadataExample`)

Demonstrates extracting and displaying cryptographic metadata, version chronologies, and file digests directly from an **OCFL Object's** `inventory.json`.

---

## Overview

Inspects the core data model stored inside `inventory.json`:
- **Object Attributes**: Object ID, spec version, digest algorithm, HEAD version.
- **Versions**: Array of version items with timestamps, commit messages, and committer identities.
- **Manifest**: Mapping of cryptographic hash values to physical content files.
- **State per Version**: Logical file paths associated with each content digest.

```mermaid
graph TD
    Inv["inventory.json"]
    Header["id: 'my-object-1'<br/>type: 'https://ocfl.io/1.1/spec/#inventory'<br/>digestAlgorithm: 'sha512'<br/>head: 'v2'"]
    Versions["versions:<br/>v1 (created, message, user, state)<br/>v2 (created, message, user, state)"]
    Manifest["manifest:<br/>hashA -> [v1/content/file1.txt]<br/>hashB -> [v1/content/docs/note.md]<br/>hashC -> [v2/content/notes/summary.txt]"]

    Inv --> Header
    Inv --> Versions
    Inv --> Manifest
```

---

## Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Developer / CLI
    participant Ex as ObjectMetadataExample
    participant Core as Ocfl
    participant Meta as MetadataExtractor
    participant Obj as OcflObject

    Dev->>Ex: run -path ./my-storage-root -id my-object-1
    Ex->>Core: extractMetadata(objectPath)
    Core->>Obj: read inventory.json
    Obj-->>Core: Inventory model
    Core->>Meta: format metadata report
    Meta-->>Ex: Formatted Metadata record
    Ex->>Dev: Print version timeline & hash mapping table
```

---

## Java Code Walkthrough

```java
package org.objectspace.gocfl.examples.object;

import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.metadata.Metadata;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;

import java.nio.file.Path;

public class ObjectMetadataExample {

    public static void main(String[] args) throws Exception {
        Path storageRootPath = Path.of("./my-storage-root");
        String objectId = "my-object-1";

        StorageRoot storageRoot = Ocfl.loadStorageRoot(storageRootPath);
        Path objectPath = storageRootPath.resolve(storageRoot.idToFolder(objectId));

        // Extract metadata record from inventory.json
        Metadata metadata = Ocfl.extractMetadata(objectPath);

        System.out.println("Object ID        : " + metadata.getId());
        System.out.println("Head Version     : " + metadata.getHead());
        System.out.println("Digest Algorithm : " + metadata.getDigestAlgorithm());
        System.out.println("Total Versions   : " + metadata.getVersions().size());
        System.out.println("Total Files      : " + metadata.getFiles().size());
    }
}
```

---

## Running the Example

### Command

```powershell
.\mvnw.cmd -pl :gocfl-examples compile exec:java `
    -Dexec.mainClass="org.objectspace.gocfl.examples.object.ObjectMetadataExample" `
    -Dexec.args="-path ./my-storage-root -id my-object-1"
```

### CLI Parameters

| Flag | Default | Description |
|---|---|---|
| `-path <path>` | *(Required)* | Path to the OCFL Storage Root. |
| `-id <object_id>` | `my-object-id` | Identifier of the OCFL object. |
| `-objectpath <path>` | *(Optional)* | Direct path to the object directory. |
