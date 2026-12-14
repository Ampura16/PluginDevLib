# Generated Javadoc namespace and branding sync

## Scope

Updated the generated Javadoc tree at `javadoc/` in place, preserving its existing translated content and styling rather than regenerating it.

- Replaced the package namespace `top.brmc.fo` with `top.brmc.devlib` in generated pages, indexes, and metadata.
- Replaced old package URL paths `top/brmc/fo` with `top/brmc/devlib`.
- Moved the 378 generated package/class files from `javadoc/top/brmc/fo/` to `javadoc/top/brmc/devlib/`.
- Replaced standalone legacy framework branding with `PluginDevLib` throughout the Javadoc. API identifiers have since been renamed to match (for example, `setPluginDevLibHeader`).

## Validation

- No exact `top.brmc.fo` or `top/brmc/fo` references remain under `javadoc/`.
- No standalone legacy framework branding remains; the main index and overview titles display `PluginDevLib`.
- The root package links checked resolve, and a full scan validated 18,659 local Javadoc links containing the new package path with 0 broken targets.
- The package summary and core class page are present under `javadoc/top/brmc/devlib/`.

## Repository note

The generated `javadoc/` output is git-ignored, so this is a local workspace update and was not committed or pushed. This report is kept under `docs/` per the workspace reporting convention.
