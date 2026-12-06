# ARestock

Touhou Little Maid addon targeting Minecraft 1.21.1, NeoForge 21.1.x, and Touhou Little Maid 1.5.4.

## Planned behavior

- Add the `ARestock` maid task.
- Configure requested item identifiers in the existing TLM task configuration panel.
- Search chests and crafting tables inside the maid restriction area.
- Recursively craft required intermediate ingredients from available recipes.
- Deposit requested output items into detected storage chests.

## Development

Gradle dependency and configuration caching are enabled. Automated in-game tests will use NeoForge GameTest. No GitHub Actions build workflow is used.

Build:
```bash
gradle build
gradle runGameTestServer
```

The project is currently at the bootstrap stage. The task AI, persistent configuration, existing-menu integration, crafting planner, and passing GameTests are not implemented yet. Do not treat this scaffold as a playable release.
