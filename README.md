# ARestock

A Touhou Little Maid addon for Minecraft 1.21.1 / NeoForge.

## Target compatibility

- Minecraft: 1.21.1
- NeoForge: 21.1.x
- Touhou Little Maid: 1.5.4-neoforge+mc1.21.1
- Java: 21

## Planned feature

Adds the `ARestock` maid task. The maid will use configured item targets, inspect chests and crafting tables inside her restriction area, recursively craft missing intermediate ingredients from available recipes, and deposit the requested outputs into the configured storage area.

Task configuration is intended to use the existing Touhou Little Maid task configuration panel. No replacement GUI is planned.

## Development

The project will use Gradle dependency caching and NeoForge GameTest for automated in-game tests. No GitHub Actions build workflow is used.

Build locally with:

```bash
gradle build
gradle runGameTestServer
```

The final distributable JAR is produced under `build/libs/` after a successful build.

## Status

Project bootstrap only. The task implementation and verified distributable have not yet been completed.
