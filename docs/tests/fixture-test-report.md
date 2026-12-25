# OCFL Fixture Test Report (`gocfl-cli`)

This report documents a live OCFL specification fixture test run executed with `gocfl-cli` directly against the official OCFL fixtures GitHub archive.

- **Date:** 2026-12-25
- **Source URL:** `https://github.com/OCFL/fixtures/archive/refs/heads/main.zip`
- **Source Type:** `url-zip` (downloaded and extracted automatically by `gocfl test`)
- **Command:**
  ```powershell
  .\gocfl-cli\run-cli.ps1 --log-level ERROR test https://github.com/OCFL/fixtures/archive/refs/heads/main.zip --report-md docs/tests/fixture-test-report.md
  ```
- **Platform:** Windows (using the GitHub `.zip` archive so line endings stay LF and checksums remain byte-exact)

---

## Summary

| OCFL Version | Category | Total | Passed | Failed | Skipped |
| :--- | :--- | ---: | ---: | ---: | ---: |
| **1.0** | `good-objects` | 10 | **10** | 0 | 0 |
| **1.0** | `warn-objects` | 14 | **14** | 0 | 0 |
| **1.0** | `bad-objects` | 52 | **31** | 21 | 0 |
| **1.1** | `good-objects` | 12 | **12** | 0 | 0 |
| **1.1** | `warn-objects` | 13 | **13** | 0 | 0 |
| **1.1** | `bad-objects` | 55 | **32** | 23 | 0 |
| **Total** | **All** | **156** | **112** | **44** | **0** |

### Key Observations

- **100% of `good-objects` passed** (10/10 for OCFL 1.0, 12/12 for OCFL 1.1).
- **100% of `warn-objects` passed** (14/14 for OCFL 1.0, 13/13 for OCFL 1.1).
- All **44 failures** are `bad-objects` that are currently reported as valid instead of invalid (`expected invalid, got valid`), spanning checks such as:
  - Previous-version / historical inventory checks (`E023_old_manifest_missing_entries`, `E046_root_not_most_recent`, `E060_version_inventory_digest_mismatch`, `E064_different_root_and_latest_inventories`, `E066_*`, `E092_algorithm_change_incorrect_digest`)
  - Structural & field-level validation (`E023_extra_file`, `E025_wrong_digest_algorithm`, `E036_no_head`, `E037_inconsistent_id`, `E040_wrong_version_in_version_dir`, `E041_no_manifest`, `E049_created_*`, `E050_manifest_digest_wrong_case`, `E061_invalid_sidecar`)
  - Logical path, duplicate digest, spec-version, and unused-file checks (`E095_conflicting_logical_paths`, `E096_manifest_duplicate_digests`, `E097_fixity_duplicate_digests`, `E103_older_spec_v2`, `E107_file_in_manifest_not_used`)

### Why Use the GitHub `.zip` Archive on Windows?

When fixtures are checked out with Git on Windows using `core.autocrlf=true`, text files (`inventory.json`, content `.txt` files, etc.) receive CRLF line endings. This breaks SHA-512 sidecar and manifest digests and causes false-positive `E060`/`E092` failures across valid fixtures. Passing the GitHub `.zip` URL directly to `gocfl test` avoids CRLF conversion entirely:

```powershell
# Recommended on Windows (and works identically on Linux/macOS):
.\gocfl-cli\run-cli.ps1 test https://github.com/OCFL/fixtures/archive/refs/heads/main.zip --report-md report.md
```

---

## Reproducing the Fixture Test

### Against the Official GitHub ZIP URL

```powershell
.\gocfl-cli\run-cli.ps1 --log-level ERROR test https://github.com/OCFL/fixtures/archive/refs/heads/main.zip --report-md report.md
```

### Against a Local ZIP Archive

```powershell
.\gocfl-cli\run-cli.ps1 test C:\path\to\fixtures-main.zip --report-md report.md
```

### Filtering to a Single Fixture

```powershell
.\gocfl-cli\run-cli.ps1 test https://github.com/OCFL/fixtures/archive/refs/heads/main.zip -p minimal_one_version_one_file
```

---

## Raw Markdown Report Output

The table below is the verbatim output produced by `gocfl test --report-md`:

- Source: `https://github.com/OCFL/fixtures/archive/refs/heads/main.zip`
- Source type: `url-zip`

| Status | Category | Fixture | Detail |
| --- | --- | --- | --- |
| PASS | 1.0/bad-objects | `E001_extra_dir_in_root` | 1 error(s) |
| PASS | 1.0/bad-objects | `E001_extra_file_in_root` | 1 error(s) |
| PASS | 1.0/bad-objects | `E001_invalid_version_format` | 3 error(s) |
| PASS | 1.0/bad-objects | `E001_v2_file_in_root` | 1 error(s) |
| PASS | 1.0/bad-objects | `E003_E063_empty` | Cannot find inventory file at 'inventory.json' in object root |
| PASS | 1.0/bad-objects | `E003_no_decl` | 2 error(s) |
| PASS | 1.0/bad-objects | `E007_bad_declaration_contents` | 1 error(s) |
| PASS | 1.0/bad-objects | `E008_E036_no_versions_no_head` | 1 error(s) |
| PASS | 1.0/bad-objects | `E010_missing_versions` | 1 error(s) |
| PASS | 1.0/bad-objects | `E010_skipped_versions` | 8 error(s) |
| PASS | 1.0/bad-objects | `E011_E013_invalid_padded_head_version` | 1 error(s) |
| PASS | 1.0/bad-objects | `E015_content_not_in_content_dir` | 3 error(s) |
| PASS | 1.0/bad-objects | `E017_invalid_content_dir` | 3 error(s) |
| PASS | 1.0/bad-objects | `E019_inconsistent_content_dir` | 1 error(s) |
| FAIL | 1.0/bad-objects | `E023_extra_file` | expected invalid, got valid |
| FAIL | 1.0/bad-objects | `E023_old_manifest_missing_entries` | expected invalid, got valid |
| FAIL | 1.0/bad-objects | `E025_wrong_digest_algorithm` | expected invalid, got valid |
| FAIL | 1.0/bad-objects | `E036_no_head` | expected invalid, got valid |
| PASS | 1.0/bad-objects | `E036_no_id` | 1 error(s) |
| FAIL | 1.0/bad-objects | `E037_inconsistent_id` | expected invalid, got valid |
| PASS | 1.0/bad-objects | `E040_head_not_most_recent` | 1 error(s) |
| PASS | 1.0/bad-objects | `E040_wrong_head_doesnt_exist` | 1 error(s) |
| PASS | 1.0/bad-objects | `E040_wrong_head_format` | Failed to parse Inventory from JSON: Cannot construct instance of `org.objectspace.gocfl.ocfl.inventory.VersionNumber` (although at least one Creator exists): cannot deserialize from Object value (no delegate- or property-based Creator) at [Source: REDACTED (`StreamReadFeature.INCLUDE_SOURCE_IN_LOCATION` disabled); line: 10, column: 11] (through reference chain: org.objectspace.gocfl.ocfl.inventory.impl.v10.InventoryV10["head"]) |
| FAIL | 1.0/bad-objects | `E040_wrong_version_in_version_dir` | expected invalid, got valid |
| FAIL | 1.0/bad-objects | `E041_no_manifest` | expected invalid, got valid |
| FAIL | 1.0/bad-objects | `E046_root_not_most_recent` | expected invalid, got valid |
| PASS | 1.0/bad-objects | `E049_E050_E054_bad_version_block_values` | Failed to parse Inventory from JSON: Unrecognized field "key" (class org.objectspace.gocfl.ocfl.inventory.impl.v11.VersionV11), not marked as ignorable (4 known properties: "created", "state", "user", "message"]) at [Source: REDACTED (`StreamReadFeature.INCLUDE_SOURCE_IN_LOCATION` disabled); line: 13, column: 58] (through reference chain: org.objectspace.gocfl.ocfl.inventory.impl.v10.InventoryV10["versions"]->java.util.LinkedHashMap["v1"]->org.objectspace.gocfl.ocfl.inventory.impl.v11.VersionV11["key"]) |
| FAIL | 1.0/bad-objects | `E049_created_no_timezone` | expected invalid, got valid |
| FAIL | 1.0/bad-objects | `E049_created_not_to_seconds` | expected invalid, got valid |
| FAIL | 1.0/bad-objects | `E050_manifest_digest_wrong_case` | expected invalid, got valid |
| PASS | 1.0/bad-objects | `E053_E052_invalid_logical_paths` | 11 error(s) |
| PASS | 1.0/bad-objects | `E058_no_sidecar` | 1 error(s) |
| PASS | 1.0/bad-objects | `E060_E064_root_inventory_digest_mismatch` | 1 error(s) |
| FAIL | 1.0/bad-objects | `E060_version_inventory_digest_mismatch` | expected invalid, got valid |
| FAIL | 1.0/bad-objects | `E061_invalid_sidecar` | expected invalid, got valid |
| PASS | 1.0/bad-objects | `E063_no_inv` | Cannot find inventory file at 'inventory.json' in object root |
| FAIL | 1.0/bad-objects | `E064_different_root_and_latest_inventories` | expected invalid, got valid |
| FAIL | 1.0/bad-objects | `E066_E092_old_manifest_digest_incorrect` | expected invalid, got valid |
| FAIL | 1.0/bad-objects | `E066_algorithm_change_state_mismatch` | expected invalid, got valid |
| FAIL | 1.0/bad-objects | `E066_inconsistent_version_state` | expected invalid, got valid |
| PASS | 1.0/bad-objects | `E067_file_in_extensions_dir` | 1 error(s) |
| PASS | 1.0/bad-objects | `E092_E093_content_path_does_not_exist` | 1 error(s) |
| FAIL | 1.0/bad-objects | `E092_algorithm_change_incorrect_digest` | expected invalid, got valid |
| PASS | 1.0/bad-objects | `E092_content_file_digest_mismatch` | 1 error(s) |
| PASS | 1.0/bad-objects | `E093_fixity_digest_mismatch` | 1 error(s) |
| FAIL | 1.0/bad-objects | `E095_conflicting_logical_paths` | expected invalid, got valid |
| PASS | 1.0/bad-objects | `E095_non_unique_logical_paths` | 3 error(s) |
| FAIL | 1.0/bad-objects | `E096_manifest_duplicate_digests` | expected invalid, got valid |
| FAIL | 1.0/bad-objects | `E097_fixity_duplicate_digests` | expected invalid, got valid |
| PASS | 1.0/bad-objects | `E100_E099_fixity_invalid_content_paths` | 3 error(s) |
| PASS | 1.0/bad-objects | `E100_E099_manifest_invalid_content_paths` | 7 error(s) |
| PASS | 1.0/bad-objects | `E101_non_unique_content_paths` | 2 error(s) |
| PASS | 1.0/good-objects | `minimal_content_dir_called_stuff` | |
| PASS | 1.0/good-objects | `minimal_logs_directory_one_log_file` | |
| PASS | 1.0/good-objects | `minimal_mixed_digests` | |
| PASS | 1.0/good-objects | `minimal_no_content` | |
| PASS | 1.0/good-objects | `minimal_one_version_one_file` | |
| PASS | 1.0/good-objects | `minimal_uppercase_digests` | |
| PASS | 1.0/good-objects | `ocfl_object_all_fixity_digests` | |
| PASS | 1.0/good-objects | `spec-ex-full` | |
| PASS | 1.0/good-objects | `updates_all_actions` | |
| PASS | 1.0/good-objects | `updates_three_versions_one_file` | |
| PASS | 1.0/warn-objects | `W001_W004_W005_zero_padded_versions` | |
| PASS | 1.0/warn-objects | `W001_zero_padded_versions` | |
| PASS | 1.0/warn-objects | `W002_extra_dir_in_version_dir` | |
| PASS | 1.0/warn-objects | `W004_uses_sha256` | |
| PASS | 1.0/warn-objects | `W004_versions_diff_digests` | |
| PASS | 1.0/warn-objects | `W005_id_not_uri` | |
| PASS | 1.0/warn-objects | `W007_no_message_or_user` | |
| PASS | 1.0/warn-objects | `W007_spec-ex-diff-paths` | |
| PASS | 1.0/warn-objects | `W008_user_no_address` | |
| PASS | 1.0/warn-objects | `W009_spec-ex-minimal` | |
| PASS | 1.0/warn-objects | `W009_user_address_not_uri` | |
| PASS | 1.0/warn-objects | `W010_no_version_inventory` | |
| PASS | 1.0/warn-objects | `W011_version_inv_diff_metadata` | |
| PASS | 1.0/warn-objects | `W013_unregistered_extension` | |
| PASS | 1.1/bad-objects | `E001_extra_dir_in_root` | 1 error(s) |
| PASS | 1.1/bad-objects | `E001_extra_file_in_root` | 1 error(s) |
| PASS | 1.1/bad-objects | `E001_invalid_version_format` | 3 error(s) |
| PASS | 1.1/bad-objects | `E001_v2_file_in_root` | 1 error(s) |
| PASS | 1.1/bad-objects | `E003_E063_empty` | Cannot find inventory file at 'inventory.json' in object root |
| PASS | 1.1/bad-objects | `E003_no_decl` | 2 error(s) |
| PASS | 1.1/bad-objects | `E007_bad_declaration_contents` | 1 error(s) |
| PASS | 1.1/bad-objects | `E008_E036_no_versions_no_head` | 1 error(s) |
| PASS | 1.1/bad-objects | `E010_missing_versions` | 1 error(s) |
| PASS | 1.1/bad-objects | `E010_skipped_versions` | 8 error(s) |
| PASS | 1.1/bad-objects | `E011_E013_invalid_padded_head_version` | 1 error(s) |
| PASS | 1.1/bad-objects | `E015_content_not_in_content_dir` | 3 error(s) |
| PASS | 1.1/bad-objects | `E017_invalid_content_dir` | 3 error(s) |
| PASS | 1.1/bad-objects | `E019_inconsistent_content_dir` | 1 error(s) |
| FAIL | 1.1/bad-objects | `E023_extra_file` | expected invalid, got valid |
| FAIL | 1.1/bad-objects | `E023_old_manifest_missing_entries` | expected invalid, got valid |
| FAIL | 1.1/bad-objects | `E025_wrong_digest_algorithm` | expected invalid, got valid |
| FAIL | 1.1/bad-objects | `E036_no_head` | expected invalid, got valid |
| PASS | 1.1/bad-objects | `E036_no_id` | 1 error(s) |
| FAIL | 1.1/bad-objects | `E037_inconsistent_id` | expected invalid, got valid |
| PASS | 1.1/bad-objects | `E040_head_not_most_recent` | 1 error(s) |
| PASS | 1.1/bad-objects | `E040_wrong_head_doesnt_exist` | 1 error(s) |
| PASS | 1.1/bad-objects | `E040_wrong_head_format` | Failed to parse Inventory from JSON: Cannot construct instance of `org.objectspace.gocfl.ocfl.inventory.VersionNumber` (although at least one Creator exists): cannot deserialize from Object value (no delegate- or property-based Creator) at [Source: REDACTED (`StreamReadFeature.INCLUDE_SOURCE_IN_LOCATION` disabled); line: 10, column: 11] (through reference chain: org.objectspace.gocfl.ocfl.inventory.impl.v11.InventoryV11["head"]) |
| FAIL | 1.1/bad-objects | `E040_wrong_version_in_version_dir` | expected invalid, got valid |
| FAIL | 1.1/bad-objects | `E041_no_manifest` | expected invalid, got valid |
| FAIL | 1.1/bad-objects | `E046_root_not_most_recent` | expected invalid, got valid |
| PASS | 1.1/bad-objects | `E049_E050_E054_bad_version_block_values` | Failed to parse Inventory from JSON: Unrecognized field "key" (class org.objectspace.gocfl.ocfl.inventory.impl.v11.VersionV11), not marked as ignorable (4 known properties: "created", "state", "user", "message"]) at [Source: REDACTED (`StreamReadFeature.INCLUDE_SOURCE_IN_LOCATION` disabled); line: 13, column: 58] (through reference chain: org.objectspace.gocfl.ocfl.inventory.impl.v11.InventoryV11["versions"]->java.util.LinkedHashMap["v1"]->org.objectspace.gocfl.ocfl.inventory.impl.v11.VersionV11["key"]) |
| FAIL | 1.1/bad-objects | `E049_created_no_timezone` | expected invalid, got valid |
| FAIL | 1.1/bad-objects | `E049_created_not_to_seconds` | expected invalid, got valid |
| FAIL | 1.1/bad-objects | `E050_manifest_digest_wrong_case` | expected invalid, got valid |
| PASS | 1.1/bad-objects | `E050_state_digest_not_in_manifest` | 1 error(s) |
| PASS | 1.1/bad-objects | `E053_E052_invalid_logical_paths` | 11 error(s) |
| PASS | 1.1/bad-objects | `E058_no_sidecar` | 1 error(s) |
| PASS | 1.1/bad-objects | `E060_E064_root_inventory_digest_mismatch` | 1 error(s) |
| FAIL | 1.1/bad-objects | `E060_version_inventory_digest_mismatch` | expected invalid, got valid |
| FAIL | 1.1/bad-objects | `E061_invalid_sidecar` | expected invalid, got valid |
| PASS | 1.1/bad-objects | `E063_no_inv` | Cannot find inventory file at 'inventory.json' in object root |
| FAIL | 1.1/bad-objects | `E064_different_root_and_latest_inventories` | expected invalid, got valid |
| FAIL | 1.1/bad-objects | `E066_E092_old_manifest_digest_incorrect` | expected invalid, got valid |
| FAIL | 1.1/bad-objects | `E066_algorithm_change_state_mismatch` | expected invalid, got valid |
| FAIL | 1.1/bad-objects | `E066_inconsistent_version_state` | expected invalid, got valid |
| PASS | 1.1/bad-objects | `E067_file_in_extensions_dir` | 1 error(s) |
| PASS | 1.1/bad-objects | `E092_E093_content_path_does_not_exist` | 1 error(s) |
| FAIL | 1.1/bad-objects | `E092_algorithm_change_incorrect_digest` | expected invalid, got valid |
| PASS | 1.1/bad-objects | `E092_content_file_digest_mismatch` | 1 error(s) |
| PASS | 1.1/bad-objects | `E093_fixity_digest_mismatch` | 1 error(s) |
| FAIL | 1.1/bad-objects | `E095_conflicting_logical_paths` | expected invalid, got valid |
| PASS | 1.1/bad-objects | `E095_non_unique_logical_paths` | 3 error(s) |
| FAIL | 1.1/bad-objects | `E096_manifest_duplicate_digests` | expected invalid, got valid |
| FAIL | 1.1/bad-objects | `E097_fixity_duplicate_digests` | expected invalid, got valid |
| PASS | 1.1/bad-objects | `E100_E099_fixity_invalid_content_paths` | 3 error(s) |
| PASS | 1.1/bad-objects | `E100_E099_manifest_invalid_content_paths` | 7 error(s) |
| PASS | 1.1/bad-objects | `E101_non_unique_content_paths` | 2 error(s) |
| FAIL | 1.1/bad-objects | `E103_older_spec_v2` | expected invalid, got valid |
| FAIL | 1.1/bad-objects | `E107_file_in_manifest_not_used` | expected invalid, got valid |
| PASS | 1.1/good-objects | `diff_files_same_md5` | |
| PASS | 1.1/good-objects | `minimal_content_dir_called_stuff` | |
| PASS | 1.1/good-objects | `minimal_logs_directory_one_log_file` | |
| PASS | 1.1/good-objects | `minimal_mixed_digests` | |
| PASS | 1.1/good-objects | `minimal_no_content` | |
| PASS | 1.1/good-objects | `minimal_one_version_one_file` | |
| PASS | 1.1/good-objects | `minimal_uppercase_digests` | |
| PASS | 1.1/good-objects | `ocfl_object_all_fixity_digests` | |
| PASS | 1.1/good-objects | `spec-ex-full` | |
| PASS | 1.1/good-objects | `updates_all_actions` | |
| PASS | 1.1/good-objects | `updates_three_versions_one_file` | |
| PASS | 1.1/warn-objects | `W001_W004_W005_zero_padded_versions` | |
| PASS | 1.1/warn-objects | `W001_zero_padded_versions` | |
| PASS | 1.1/warn-objects | `W002_extra_dir_in_version_dir` | |
| PASS | 1.1/warn-objects | `W004_uses_sha256` | |
| PASS | 1.1/warn-objects | `W004_versions_diff_digests` | |
| PASS | 1.1/warn-objects | `W005_id_not_uri` | |
| PASS | 1.1/warn-objects | `W007_no_message_or_user` | |
| PASS | 1.1/warn-objects | `W007_spec-ex-diff-paths` | |
| PASS | 1.1/warn-objects | `W008_user_no_address` | |
| PASS | 1.1/warn-objects | `W009_user_address_not_uri` | |
| PASS | 1.1/warn-objects | `W010_no_version_inventory` | |
| PASS | 1.1/warn-objects | `W011_version_inv_diff_metadata` | |
| PASS | 1.1/warn-objects | `W013_unregistered_extension` | |

Fixture test summary: 112 passed, 44 failed, 0 skipped
