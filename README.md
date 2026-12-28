<img src="logo.png" alt="Creature Mesh Cache logo" width="128">

# Creature Mesh Cache

A client-side Forge mod for Minecraft 1.16.5 that makes Lycanites Mobs creatures cheaper to draw. They look exactly the same.

## How it works

Lycanites Mobs prepares each model again for every frame. This mod keeps the fixed part (points, texture positions, normals) in memory, calculates each shared point once, and writes the result straight into the game's vertex buffer.

- `rhmesh.js` adds one call at the start of the Lycanites drawing method, using a Forge coremod.
- `Hook` is the only class called by Lycanites Mobs. It applies the filter and catches any incompatibility.
- `MeshWriter` does the work. The first time a part is used, it is drawn both ways off screen and every byte is compared. If the buffer or its format is unusual, Lycanites Mobs draws the part as usual.
- `Settings` uses the standard Forge config.
- `latest.log` contains `Direct creature drawing is active` when the fast path is used.

## Results
Measured on 6 creature models, in a small test game with Lycanites Mobs and Rubidium:

- Preparing the models took about **40 ms instead of 220 ms** for the same work.
- The data sent to the graphics card was **identical** in all 216 comparisons.

This is only one part of drawing a frame, so FPS will not go up by the same amount. You will notice it most when many Lycanites creatures are on screen.

## Installation

Put the `.jar` in the `mods` folder of your game, with Lycanites Mobs. It needs Minecraft 1.16.5 and Forge 36.2.42. Servers do not need it.

## Settings
The file is `config/creature-mesh-cache.toml`. Changes are applied **without restarting the game**, a few seconds after the file is saved. You can also use an in-game config screen such as [Configured](https://www.curseforge.com/minecraft/mc-mods/configured) (optional).

- `enabled`: turns the mod on or off.
- `filterMode`: `EXCLUDE` speeds up every creature except the ones in the list. `ONLY` speeds up just the ones in the list.
- `creatures`: the list, written as `mod:mob`. `*` replaces any text.

```toml
[filter]
filterMode = "EXCLUDE"
creatures = ["lycanitesmobs:grue", "lycanitesmobs:astaroth*"]
```

Modpack authors can ship this file with their own choices. Each player can still change it.

## Good to know

- Tested with Lycanites Mobs 2.3.3.3. Other versions for Minecraft 1.16.5 are accepted, but have not been tested.
- Each model is checked against the normal drawing the first time it is used. If something does not match, the mod turns itself off until the next start and creatures are drawn as usual.
- Only creatures from Lycanites Mobs are changed. Adding `minecraft:zombie` to the list has no effect.
- Uses a little more memory to store the models.
- OptiFine and shaders have not been tested.
- Unofficial add-on, not affiliated with Lycanites Mobs. It does not include any of its code or models.

## Building

The project does not use Gradle. On Windows, with PowerShell 7, a JDK (9 to 25) and Forge 1.16.5-36.2.42 already installed and started once:

```powershell
./build.ps1 -Lycanites "path\to\lycanitesmobs-1.16.5-2.3.3.3.jar"
```

If your game is not in the default CurseForge folder, add `-Libraries "path\to\libraries"`. The file is created in `build`.

The code uses SRG names such as `func_181670_b`, because it is compiled directly against the installed game.

## Reporting a bug

Open an issue with your Forge version, your mod list and the `logs/latest.log` file. Remove any private information from the log first.

## License

[MIT](LICENSE). Lycanites Mobs belongs to its authors and is not included here.

Designed and tested by KneaXy, with code written by AI tools (Claude and Codex).
