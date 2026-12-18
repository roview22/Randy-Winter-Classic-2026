# RandyWinterClassic26 — Fabric mod for Minecraft Java 26.4.1

## Versions
Minecraft 26.4.1 · Java 25 · Fabric Loader 0.20.x · Fabric API (see gradle.properties)
Loom 1.19 · Gradle 9.8

## Project layout
- src/main = common/server code. src/client = client-only code.
- Client-only code (renderers, screens, keybinds, client registries) goes in src/client.
  Never reference client classes from src/main.
- Data generation is enabled. Generate recipes, loot tables, models, blockstates,
  tags and lang files with datagen providers, not hand-written JSON.
  Run ./gradlew runDatagen after changing providers.

## Rules
- Minecraft 26.x is UNOBFUSCATED. Use Mojang's official names only
  (e.g. net.minecraft.world.level.block.Block). Never use Yarn or Intermediary
  names, and never add a `mappings` line to build.gradle.
- Gradle: use `implementation`/`compileOnly`, not `modImplementation`;
  the output task is `jar`, not `remapJar`.
- fabric.mod.json depends on "fabric-api", never "fabric".
- Your training data predates 26.4. Before using any vanilla or Fabric API
  class/method, verify it exists by searching the decompiled sources
  (run ./gradlew genSources if missing). Never guess signatures.
- Removed in 26.4: BlockEntityRendererRegistry, EntityRendererRegistry,
  ArgumentTypeRegistry, PoiHelper. Use the vanilla replacements / new client registry.

## Workflow
- After every change run ./gradlew build and fix all errors before saying you're done.
- Don't run ./gradlew runClient — I test in-game myself.
- Commit after each working feature.
