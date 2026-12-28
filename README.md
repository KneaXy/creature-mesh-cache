<img src="logo.png" alt="Creature Mesh Cache logo" width="128">

# Creature Mesh Cache

A client-side Forge mod for Minecraft 1.16.5 that makes Lycanites Mobs creatures cheaper to draw. They look exactly the same.

## How it works

Lycanites Mobs prepares each model again for every frame. This mod keeps the fixed part (points, texture positions, normals) in memory, calculates each shared point once, and writes the result straight into the game's vertex buffer.

- `rhmesh.js` adds one call at the start of the Lycanites drawing method, using a Forge coremod.
- `MeshWriter` does the work. If the buffer or its format is unusual, it uses the normal vertex methods instead.
- `latest.log` contains `Direct creature drawing is active` when the fast path is used.

## Results
Measured on 6 creature models, in a small test game with Lycanites Mobs and Rubidium:

- Preparing the models took about **40 ms instead of 220 ms** for the same work.
- The data sent to the graphics card was **identical** in all 216 comparisons.

This is only one part of drawing a frame, so FPS will not go up by the same amount. You will notice it most when many Lycanites creatures are on screen.

## Installation

Put the `.jar` in the `mods` folder of your game, with Lycanites Mobs 2.3.3.3 or newer. It needs Minecraft 1.16.5 and Forge 36.2.42. Servers do not need it.

## Good to know

- Tested with Lycanites Mobs 2.3.3.3. Newer versions are accepted but have not been tested. If their drawing method is no longer recognized, this mod leaves it unchanged.
- Uses a little more memory to store the models.
- Does nothing for creatures from other mods.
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
