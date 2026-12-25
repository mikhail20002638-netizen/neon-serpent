# Neon Serpent

A client-side cyberpunk Snake arcade mod for **Minecraft 1.21.11 + Fabric**.

## Features

- Open the arcade with `/snake`.
- Centered neon interface with a responsive layout.
- Snake segments and food use vanilla Minecraft block-item textures.
- Smooth movement between grid cells.
- WASD or arrow-key controls.
- No game over: walls wrap around and the snake phases through itself.
- Collectibles: apples (+20), golden apples (+30), and rare energy crystals (+50).
- A Nether Star relic is awarded for every 100 points; the collection is saved between sessions.
- Speed increases every five collected items.
- Personal top-five scoreboard saved in the Minecraft config directory.
- Press **Esc** to pause and close the screen. Run `/snake` again and press **START / RESUME** to continue.

## Requirements

- Minecraft 1.21.11
- Fabric Loader 0.20.1 or newer
- Fabric API 0.141.7+1.21.11
- Java 21 or newer to run Minecraft and the compiled mod
- JDK 25 and Gradle 9.9.4 to build with the current Fabric Loom snapshot (the compiler targets Java 21 bytecode)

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

The GitHub Actions workflow builds the mod on every push and pull request. Download the jar from the workflow's **Artifacts** section. Push a version tag such as `v1.0.0` to also publish a GitHub Release with the distributable mod JAR.

## Install

1. Install Fabric Loader for Minecraft 1.21.11.
2. Install Fabric API for Minecraft 1.21.11.
3. Put `neon-serpent-1.0.0.jar` into the Minecraft `mods` folder.
4. Launch the Fabric profile and enter `/snake` in chat.

## Gameplay

- A normal apple grants **20 points**, a golden apple grants **30 points**, and a rare energy crystal grants **50 points**. Every collectible adds one segment.
- Every **100 points** awards one collectible **Nether Star relic**. Relics are counted in the arcade and saved between sessions; they are not added to the player's Minecraft inventory.
- Every five collectibles increase the speed.
- The playfield wraps at its edges.
- Touching the snake's own body triggers **Cyber Phase**: the snake passes through itself without losing progress.
- The run ends only when every cell on the board is occupied.

The top-five records are saved to `.minecraft/config/neon-serpent-scores.txt`.

### Local player progress

Scores, relic totals, selected skin, and skin-unlock notifications are stored in the local Minecraft instance's `config` directory (`neon-serpent-*.txt`). These files are created while the game runs and are **not included in the distributable mod JAR**. Sharing only the mod JAR with another player starts with that player's own local progress. Do not copy your `.minecraft/config/neon-serpent-*.txt` files when sharing the modpack if you want the other player to start fresh.

## License

MIT. Minecraft assets are not included in this project; the mod references vanilla item/block assets supplied by the player's Minecraft installation.
