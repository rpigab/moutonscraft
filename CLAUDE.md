# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

MoutonsCraft is a Minecraft Forge mod (Minecraft 26.1.2, Forge 64.x, Java 25) that lets players control sheep: a craftable "shepherd's magic wand" fires a spell projectile; a hit sheep turns blue and is steered with IJKL keys, released with O. The README (in French) is the feature spec.

## Commands

```bash
./gradlew compileJava        # fast compile check
./gradlew build              # full build, jar in build/libs/
./gradlew runClient          # launch a dev client with the mod (working dir: run/)
./gradlew runServer          # dedicated server (--nogui)
./gradlew runGameTestServer  # headless boot that loads the full common side then exits — good smoke test for registrations/recipes without a GUI
./gradlew runData            # datagen into src/generated/resources (working dir: run-data/)
```

There are no unit tests; validation is `compileJava` + `runGameTestServer` (boots, exits 0 if the mod loads cleanly) + manual testing in `runClient`.

## Verifying Minecraft/Forge APIs

This Forge version is recent and APIs shift between versions (e.g. `ResourceLocation` is now `Identifier`, `Item#use` returns `InteractionResult`). Don't guess signatures — the full decompiled Minecraft+Forge sources are in the Gradle cache after a first build:

```
~/.gradle/caches/minecraftforge/forgegradle/mavenizer/caches/forge/net/minecraftforge/forge/<version>/patched.jar   (MC + patched Forge classes)
~/.gradle/caches/minecraftforge/forgegradle/mavenizer/caches/maven/forge/net/minecraftforge/forge/<version>/forge-<version>-sources.jar  (Forge-only classes, e.g. net.minecraftforge.event.network)
~/.gradle/caches/minecraftforge/forgegradle/mavenizer/caches/minecraft_tasks/26.1.2/client.jar  (vanilla data/assets — reference for recipe/model JSON formats)
```

Unzip what you need into /tmp and grep there.

## Architecture

Single `@Mod` entrypoint: `MoutonsCraft.java` holds all `DeferredRegister`s (blocks, items, entity types, creative tabs). Never add a second `@Mod` class — duplicate mod ids crash FML at load. Every registered object needs `.setId(REGISTER.key("name"))` (or `.build(REGISTER.key(...))` for entity types).

Sheep-control feature flow:

- `ShepherdWandItem` (right click) spawns a `SheepControlSpellEntity` server-side via `Projectile.spawnProjectileFromRotation`.
- `SheepControlSpellEntity` extends `ThrowableProjectile`: zero gravity (straight flight), only collides with `Sheep` (`canHitEntity`), client-side multicolored dust trail in `tick()`, rendered with `NoopRenderer`. On hit it calls `SheepControlManager.takeControl`.
- `SheepControlManager` is the server-side source of truth: map of player UUID → controlled sheep (UUID + dimension + original `DyeColor` + last input flags). Applies movement each `ServerTickEvent.Post` via `sheep.getNavigation().moveTo(...)` relative to the controlling player's camera yaw, spawns the rising fleece sparkles, and restores the sheep's color on release/logout/server stop. One sheep per player; a sheep can't be controlled by two players.
- `client/ClientControls` (client dist only) registers the IJKL/O `KeyMapping`s and, on input *change* only, sends a flags byte to the server through `ModNetwork.CHANNEL` (Forge `SimpleChannel`, single `ControlInputPacket`). The server keeps applying the last received flags, reading the player's live yaw — no per-tick resend.

## Forge 64 / EventBus 7 conventions used here

- Events are subscribed via static `BUS` fields (`TickEvent.ServerTickEvent.Post.BUS.addListener(...)`) or `@Mod.EventBusSubscriber` + `@SubscribeEvent` on public static methods (works for both former "mod bus" and "forge bus" events). Lifecycle events use `FMLCommonSetupEvent.getBus(modBusGroup)`.
- Client-only classes (key mappings, renderers) live behind `@Mod.EventBusSubscriber(value = Dist.CLIENT)` or in `MoutonsCraft.ClientModEvents`.
- Network: `ChannelBuilder.named(...).simpleChannel().messageBuilder(...)...add().build()`; handlers get `CustomPayloadEvent.Context` (`getSender()`, `setPacketHandled`). The `messageBuilder` API is deprecated upstream but is the working documented pattern here.

## Resource layout (1.21.2+ formats)

- `assets/moutonscraft/items/<name>.json` — client item definition (`{"model": {"type": "minecraft:model", "model": "moutonscraft:item/<name>"}}`), distinct from `models/item/<name>.json`.
- `data/moutonscraft/recipe/` — singular `recipe`, not `recipes`. Ingredients are plain strings (`"minecraft:diamond"`), tags prefixed with `#` (`"#minecraft:wool"`), result is `{"id": "..."}`.
- Lang files: `en_us.json` and `fr_fr.json` must stay in sync; user-facing strings exist in both.
- `mods.toml` modid, `MoutonsCraft.MODID`, and the gametest namespace in `build.gradle` must all be `moutonscraft`.
