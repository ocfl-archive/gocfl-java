# OCFL Community Extension NNNN: Gocfl Extension Manager

* **Extension Name:** NNNN-gocfl-extension-manager
* **Authors:** Jürgen Enge (Basel)
* **Minimum OCFL Version:** 1.0
* **OCFL Community Extensions Version:** 1.0
* **Obsoletes:** n/a
* **Obsoleted by:** n/a

## Overview

This extension is used as an [initial extension](https://github.com/OCFL/extensions#optional-initial-extension)
to manage the OCFL extensions used in an OCFL storage root or object.

> One core assumption is, that the OCFL object is written as single data stream. 
> This means, that there is no possibility to access already written content for reading or updating.

There are two functionalities provided by this extension:

### Sorting of extensions

The extensions are sorted in the order they are defined in the `config.json` file. This enforces the correct execution order of the extensions. This is especially important for the extensions manipulating the object content path. 

### Exclusion of extension

Several extensions must not be executed together for the same object. For example extensions which map Object Ids to file paths must not be executed together. This extension provides a mechanism to exclude extensions from execution if conflicting extensions are enabled.

## Hook Groups

Since extensions can be used in different contexts, there are different groups of extensions which are separated by the hooks they are using. Sorting and Exclusion is configured per hook group.

### Storage Root Hook Groups
* **`StorageRootPath`**: Customizes storage root object paths and writes `ocfl_layout.json`.

### Object Hook Groups
* **`ObjectContentPath`**: Customizes file paths within version content folders.
* **`ObjectExtractPath`**: Customizes content extraction destination paths.
* **`ObjectStatePath`**: Customizes version state logical file paths.
* **`ContentChange`**: Lifecycle hooks called before and after files are added, updated, or removed.
* **`ObjectChange`**: Lifecycle hooks called before and after an object version is modified.
* **`Stream`**: Hijacks data streams for real-time checksumming or metadata indexing.
* **`Version`**: Enables extensions to trigger and populate additional object versions.
* **`FixityDigest`**: Provides additional fixity checksum algorithms.
* **`Metadata`**: Provides technical or domain metadata for reporting.
* **`Area`**: Manages dedicated content area sub-paths.

## Parameters

* **`sort`**: Map of hook group names to ordered lists of extension names.
* **`exclusion`**: Map of hook group names to lists of conflicting extension groups. Only the first active extension in each exclusion group is retained.

## Example

```json
{
  "extensionName": "NNNN-gocfl-extension-manager",
  "sort": {
    "ObjectContentPath": [
      "NNNN-direct-clean-path-layout",
      "NNNN-content-subpath"
    ]
  },
  "exclusion": {
    "ObjectContentPath": [
      [
        "NNNN-direct-clean-path-layout",
        "NNNN-direct-path-layout"
      ]
    ]
  }
}
```
