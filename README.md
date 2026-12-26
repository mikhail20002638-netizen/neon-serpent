# Neon Serpent

A cyberpunk Snake arcade mod for **Minecraft 1.21.11 + Fabric**.

## Features

- Open the arcade with `/snake` or right-click a crafted **Neon Arcade Cabinet** in the world.
- Craft and place the cabinet in Survival; it faces the player when placed.
- Neon cabinet model is built from vanilla Minecraft textures; no custom texture pack is required.
- Arcade menu: START, NEW GAME, ODDS, SKINS and THEME, plus a quick MUTE toggle.
- Snake segments and food use vanilla Minecraft block and item textures.
- Smooth movement with WASD or arrow keys.
- Apples (+10), golden apples (+20), and rare energy crystals (+40).
- Energy crystals appear with a temporary nearby danger block.
- Combo scoring, milestone rewards, unlockable skins and local personal bests.
- Press **Esc** to pause and close the game screen.
- Rare field power-ups: SLOW_MO (5s slower movement), MAGNET (6s pulls food one cell toward the head), SHEARS (cuts three tail segments without reducing score or combo) and PORTALS (8s wrap through board edges). Active timed effects appear as header badges.
- Daily challenge is deterministic for the current date: Turbo Speed, Only Apples, Boss Every 100 Points or Mirrored Controls. Every challenge grants +50% score.
- Four boss types: Sweeper, Minefield, Mirror Maze and Labyrinth. Labyrinth warns before temporary stone walls appear; colliding with an active wall ends the run.
- Five unlockable board palettes: Cyber Cyan, Nether Ember, End Void, Emerald Terminal and Amethyst Cave.
- The arcade has a persistent mute toggle. Activating its PLAYING state raises block light to level 12 and emits a short redstone pulse (15) for connected circuits.
- Decorative Neon Trophy block, craftable from gold, amethyst and sea lantern materials.
- Four server-awarded advancements: Neon Rookie (100 points), Boss Wave Survivor, Close Call (survive a self-bite tail cut) and Crystal Master (500 points). The client requests only these whitelisted advancement IDs; the server awards them without OP commands.

## Survival-friendly rewards

Milestone item rewards are limited to **3 successful claims per player per real UTC day**.
The server stores this allowance in `config/neon-serpent-daily-rewards.txt`, so it survives restarts.
After the third item reward, runs continue normally: players still earn score and unlock skins,
but no more reward items are rolled until the next UTC day. The cap applies on a dedicated
server only when this mod is installed on both the server and the client.

### Standard pool (before 300 points)

| Reward | Stack | Chance |
| --- | ---: | ---: |
| Iron ingots | 4–8 | 14% |
| Gold ingots | 3–6 | 16% |
| Emeralds | 2–4 | 14% |
| Redstone dust | 8–16 | 18% |
| Bottles o' Enchanting | 4–8 | 16% |
| Golden carrots | 4–8 | 14% |
| Ender pearls | 1–2 | 6% |
| Firework rockets | 8 | 2% |
| **Total** | | **100%** |

### Super pool (300+ points)

| Reward | Stack | Chance |
| --- | ---: | ---: |
| Diamonds | 1–3 | 25% |
| Netherite scrap | 1–2 | 15% |
| Ancient debris | 1 | 10% |
| Golden apples | 1–2 | 15% |
| Emeralds | 6–10 | 20% |
| Shulker box | 1 | 3% |
| Ender chest | 1 | 3% |
| Netherite Upgrade Template | 1 | 7% |
| Totem of Undying | 1 | 2% |
| **Total** | | **100%** |

### Boss wave bonus pool

| Reward | Stack | Chance |
| --- | ---: | ---: |
| Diamonds | 4–6 | 57% |
| Netherite ingot | 1 | 25% |
| Totem of Undying | 1 | 7% |
| Enchanted golden apple | 1 | 5% |
| Elytra | 1 | 3% |
| Nether Star | 1 | 3% |
| **Total** | | **100%** |

## Board themes

- Cyber Cyan — available from the start.
- Nether Ember — best score 100.
- End Void — best score 200.
- Emerald Terminal — best score 300.
- Amethyst Cave — best score 500.

Use THEME beside SKINS to cycle through unlocked palettes. The selected theme is saved in
`config/neon-serpent-theme.txt`; mute state is saved in `config/neon-serpent-mute.txt`.

## Crafting the Neon Trophy

Arrange a gold block above an amethyst shard, with a sea lantern at the bottom, in the center column.
The trophy is decorative and emits a soft light.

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

Personal scores, relic totals, selected skin and skin-unlock notifications stay in the local Minecraft instance's `config` directory (`neon-serpent-*.txt`). These files are not included in the distributable JAR.

## License

MIT. The mod references vanilla item and block assets supplied by the player's Minecraft installation; it does not bundle Minecraft textures.
