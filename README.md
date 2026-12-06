# ARestock

Touhou Little Maid addon targeting Minecraft 1.21.1, NeoForge 21.1.x, and Touhou Little Maid 1.5.4.

## Implemented in the development branch

- Addon entry point and TLM extension discovery.
- Registers the `ARestock` task.
- Task configuration screen based on TLM's existing `MaidTaskConfigGui` and Attack task configuration pattern.
- Item identifier input with server-side registry validation and owner checks.
- Persistent/synchronized task target data using TLM's task-data extension API.
- Scans block item-handler inventories and crafting tables within the maid restriction area.
- Builds recursive ingredient plans from live world recipes and stored chest stock.
- Executes supported vanilla crafting recipes against virtual 3x3 crafting inputs, consumes ingredients from detected inventories, handles recipe remainders, and deposits crafted outputs into detected inventories.
- Limits each scan to 16 craft operations to avoid long server ticks; later scans can continue restocking.
- Diagnostic logging for scan bounds, accessible storage, crafting tables, available stock, planned recipe steps, and execution outcomes.
- GameTests for target-data codec round-trip and a logs → planks → sticks recursive planning scenario.
- English localization.

## Important implementation notes

The maid requires at least one accessible item-handler container and one crafting table inside its restriction area. Crafting is performed server-side using the world's registered crafting recipes; the crafting table acts as a required workstation marker. Recipe outputs and container remainders are returned to detected storage. Recipes whose ingredient layout cannot be represented by the vanilla 3x3 grid are skipped. This is an initial execution implementation and still requires compilation, GameTest execution, and in-game validation before it can be considered a playable release.

## Development

Java 21 is required. Gradle dependency and configuration caching are enabled. Automated in-game tests use NeoForge GameTest.

```bash
gradle build
gradle runGameTestServer
```

The distributable JAR will be placed under `build/libs/` after a successful build and test run.
