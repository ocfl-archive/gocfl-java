# OCFL Inventory Package (`org.objectspace.gocfl.ocfl.inventory`)

This package defines the public API interfaces, domain types, and Jackson JSON mappings for the OCFL (Oxford Common File Layout) Inventory (`inventory.json`).

## Package Structure

- **`org.objectspace.gocfl.ocfl.inventory`**: Public interfaces (`Inventory`, `Version`, `Versions`, `Manifest`, `State`, `Fixity`, `User`, `InventoryFactory`) and domain types (`VersionNumber`, `DigestAlgorithm`, `InventorySpec`, `Metadata`).
- **`org.objectspace.gocfl.ocfl.inventory.impl`**: Abstract base classes (`AbstractInventory`, `AbstractVersion`, `AbstractVersions`, `AbstractManifest`, `AbstractState`, `AbstractFixity`, `AbstractUser`, `DefaultInventoryFactory`).
- **`org.objectspace.gocfl.ocfl.inventory.impl.v10`**: OCFL 1.0 specific implementations.
- **`org.objectspace.gocfl.ocfl.inventory.impl.v11`**: OCFL 1.1 specific implementations (default).
- **`org.objectspace.gocfl.ocfl.inventory.impl.v20`**: OCFL 2.0 specific implementations.

## Documentation

For full architectural diagrams, lifecycle workflows, and code examples, see:
- [**Detailed Inventory Documentation (`docs/inventory.md`)**](../../../../../../docs/inventory.md)
