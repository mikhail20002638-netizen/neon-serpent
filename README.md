# Neon Serpent

A client-side cyberpunk Snake arcade mod for **Minecraft 1.21.11 + Fabric**.

## Features

- Open the arcade with `/snake`.
- Centered neon interface with a responsive layout.
- Snake segments and food use vanilla Minecraft block-item textures.
- Smooth movement between grid cells.
- WASD or arrow-key controls.
- No game over: walls wrap around and the snake phases through itself.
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

- Each collected item grants **10 points** and adds one segment.
- Every five items increase the speed.
- The playfield wraps at its edges.
- Touching the snake's own body triggers **Cyber Phase**: the snake passes through itself without losing progress.
- The run ends only when every cell on the board is occupied.

The top-five records are saved to `.minecraft/config/neon-serpent-scores.txt`.

## License

MIT. Minecraft assets are not included in this project; the mod references vanilla item/block assets supplied by the player's Minecraft installation.
