# Neon Serpent

A cyberpunk Snake arcade mod for **Minecraft 1.21.11 + Fabric**.

## Features

- Open the arcade with `/snake` or right-click a crafted **Neon Arcade Cabinet** in the world.
- Craft and place the cabinet in Survival; it faces the player when placed.
- Neon cabinet model is built from vanilla Minecraft textures; no custom texture pack is required.
- Five-button arcade menu: START, NEW GAME, ODDS, SKINS and TOP.
- TOP shows the best 10 player scores saved by the current world/server.
- Snake segments and food use vanilla Minecraft block and item textures.
- Smooth movement with WASD or arrow keys.
- Apples (+10), golden apples (+20), and rare energy crystals (+40).
- Energy crystals appear with a temporary nearby danger block.
- Combo scoring, milestone rewards, unlockable skins and local personal bests.
- Press **Esc** to pause and close the game screen.

## Crafting the Neon Arcade Cabinet

Use a crafting table and arrange:

```
I R I
R L R
I G I
```

- **I** — Iron Ingot
- **R** — Redstone Dust
- **L** — Redstone Lamp
- **G** — Glowstone

This crafts one **Neon Arcade Cabinet**. Place it in the world and right-click it to open the arcade.

## TOP leaderboard

TOP is a **per-world/per-server** leaderboard, not a global Minecraft-wide ranking. It stores one best score per player UUID in:

```
<world folder>/data/neon_serpent_top.tsv
```

For multiplayer, install Neon Serpent and Fabric API on the server and on each player's client. Everyone connected to that same server then sees the same TOP 10. In single-player, the integrated server stores the table in that world's save.

Scores are submitted by the client when a run is recorded or when TOP is opened. The server stores the reported best score and player name, but the game is client-run, so this is not an anti-cheat verified competition.

## Requirements

- Minecraft 1.21.11
- Fabric Loader 0.20.1 or newer
- Fabric API 0.141.7+1.21.11
- Java 21 or newer to run Minecraft and the compiled mod
- JDK 25 and Gradle 9.9.4 to build with the current Fabric Loom snapshot (the compiler targets Java 21 bytecode)

## Install

1. Install Fabric Loader for Minecraft 1.21.11.
2. Install Fabric API for Minecraft 1.21.11.
3. Put `neon-serpent-1.0.0.jar` into the Minecraft `mods` folder.
4. Launch the Fabric profile, enter a world and run `/snake`, or craft and use the arcade cabinet.

For a dedicated multiplayer server, install the same mod JAR and Fabric API in the server's `mods` folder as well as on every connecting client.

## Build locally

Install JDK 25 and Gradle 9.9.4, then run:

```bash
gradle --version
gradle build
```

The distributable mod is created at:

```
build/libs/neon-serpent-1.0.0.jar
```

The GitHub Actions workflow builds the mod on every push and pull request. Download the JAR from the workflow's **Artifacts** section. Push a version tag such as `v1.0.0` to also publish a GitHub Release with the distributable mod JAR.

## Player progress

Personal scores, relic totals, selected skin and skin-unlock notifications stay in the local Minecraft instance's `config` directory (`neon-serpent-*.txt`). These files are not included in the distributable JAR. The multiplayer TOP table is saved separately by each world/server as described above.

## License

MIT. The mod references vanilla item and block assets supplied by the player's Minecraft installation; it does not bundle Minecraft textures.
