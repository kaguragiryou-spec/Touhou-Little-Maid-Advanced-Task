# ARestock

Touhou Little Maid addon targeting Minecraft 1.21.1, NeoForge 21.1.x, and Touhou Little Maid 1.5.4.

## Implemented in the development branch

- Addon entry point and TLM extension discovery.
- Registers the `ARestock` task.
- Task configuration screen based on TLM's existing `MaidTaskConfigGui` and Attack task configuration pattern.
- Item identifier input with server-side registry validation and owner checks.
- Persistent/synchronized task target data using TLM's task-data extension API.
- Scans block item-handler inventories and crafting tables within the maid restriction area.
- Builds a recursive ingredient plan from the world's crafting recipes and chest stock.
- Diagnostic logging for scan bounds, accessible storage, crafting tables, available stock, and planned recipe steps.
- GameTests for target-data codec round-trip and a logs → planks → sticks recursive planning scenario.
- English localization.

## Not implemented yet

The current branch is an active development scaffold, **not a playable release**. The recursive planner currently produces and logs plans; it does not yet consume ingredients, execute crafting on the crafting table, or deposit crafted outputs into chests. These execution steps, plus in-game validation, remain required before a distributable JAR can be called complete.

## Development

Java 21 is required. Gradle dependency and configuration caching are enabled. Automated in-game tests use NeoForge GameTest. No GitHub Actions build workflow is included.

```bash
gradle build
gradle runGameTestServer
```

The distributable JAR will be placed under `build/libs/` after a successful build and test run.
