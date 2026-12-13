# gocfl-extensions

Standard and community-registered extensions for the **Oxford Common File Layout (OCFL)** specification.

## Overview

This module provides implementations for standard and community OCFL extensions, including storage root path layouts, fixity digest registries, and path sanitization algorithms:

- **`0001-digest-algorithms`**: Registers Blake2b (160, 256, 384) and SHA (512, 256) fixity algorithms.
- **`0002-flat-direct-storage-layout`**: Direct 1:1 mapping of identifiers to storage paths.
- **`0003-hash-and-id-n-tuple-storage-layout`**: Hashed truncated N-tuple tree with an escaped identifier encapsulating leaf directory.
- **`0004-hashed-n-tuple-storage-layout`**: Pure hashed N-tuple storage hierarchy.
- **`0006-flat-omit-prefix-storage-layout`**: Flat storage root omitting identifier prefixes preceding a delimiter.
- **`0007-n-tuple-omit-prefix-storage-layout`**: Pairtree-like hierarchy from prefix-omitted IDs with zero-padding and reverse options.
- **`0009-digest-algorithms`**: Comprehensive fixity digest catalog including Blake2b variants, MD5, SHA-1, SHA-256, SHA-512, and Size.
- **`0010-differential-n-tuple-omit-prefix-storage-layout`**: Storage root hierarchy supporting differential tuple segment lengths.
- **`0011-direct-clean-path-layout`**: Path sanitization replacing dangerous characters or encoding them in `=uXXXX` hex format.
- **`0012-hash-and-no-prefix-id-n-tuple-storage-layout`**: Multi-delimiter prefix omission and hashing.

## Documentation

- [Detailed Extensions Documentation & Guide](docs/extensions.md)
