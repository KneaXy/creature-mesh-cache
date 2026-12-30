<img src="logo.png" alt="Creature Mesh Cache logo" width="128">

# Creature Mesh Cache

A client-side Forge mod for Minecraft 1.16.5 that makes creatures from Lycanites Mobs, Citadel and GeckoLib cheaper to draw. They look exactly the same.

## Which creatures?
It speeds up creatures made with any of these three mods. You need at least one of them:

- **Lycanites Mobs**
- **Citadel**, used by Alex's Mobs and Ice and Fire
- **GeckoLib**, used by many mods, such as The Graveyard

Other creatures, including the ones from Minecraft, are not changed.

## How it works

Lycanites Mobs prepares each model again for every frame. This mod keeps the fixed part (points, texture positions, normals) in memory, calculates each shared point once, and writes the result straight into the game's vertex buffer.

Citadel and GeckoLib create several temporary objects for each point, and pass every value through many small calls. This mod reads the same boxes and writes whole points straight into the buffer. Nothing is stored, so animations and changes always show.

- `rhmesh.js` adds the calls to the hooks, using a Forge coremod.
- `Hook`, `CitadelHook` and `GeckoHook` are the only classes called by the other mods. They apply the filter and catch any incompatibility, each on its own.
- `MeshWriter` draws the Lycanites Mobs models, `QuadWriter` the boxes of the two others.
- `Buffers` compares both ways of drawing, off screen and byte by byte, the first time a Lycanites Mobs part, a Citadel model class or a GeckoLib renderer is used. If the buffer or its format is unusual, the creature is drawn as usual.
- `Creatures` knows which entity is being drawn, for the filter. `Settings` uses the standard Forge config.
- `latest.log` contains `Direct creature drawing is active` (Lycanites Mobs) or `Direct drawing is active for ... models` when the fast path is used.

## Results
Measured in small test games, on the processor time only:

| Creatures | Time saved |
| --- | --- |
| Lycanites Mobs, preparing 6 models | about 75% |
| Alex's Mobs and Ice and Fire, drawing the whole creature | about 15 to 40% |
| GeckoLib creatures, drawing the whole creature | about 25 to 40% |

The data sent to the graphics card was **identical** in every comparison: 216 drawings for Lycanites Mobs, and 129 creatures from the other mods.

This is only one part of drawing a frame, so FPS will not go up by the same amount. You will notice it most when many of these creatures are on screen.

## Installation

Put the `.jar` in the `mods` folder of your game, with at least one of the mods listed above. It needs Minecraft 1.16.5 and Forge 36.2.42. Servers do not need it.

## Settings
The file is `config/creature-mesh-cache.toml`. Changes are applied **without restarting the game**, a few seconds after the file is saved. You can also use an in-game config screen such as [Configured](https://www.curseforge.com/minecraft/mc-mods/configured) (optional).

- `enabled`: turns the mod on or off.
- `filterMode`: `EXCLUDE` speeds up every creature except the ones in the list. `ONLY` speeds up just the ones in the list.
- `creatures`: the list, written as `mod:mob`. `*` replaces any text.

```toml
[filter]
filterMode = "EXCLUDE"
creatures = ["lycanitesmobs:grue", "alexsmobs:*"]
```

Modpack authors can ship this file with their own choices. Each player can still change it.

## Good to know

- Tested with Lycanites Mobs 2.3.3.3, Citadel 1.8.1 and GeckoLib 3.0.106. Other versions for Minecraft 1.16.5 are accepted, but have not been tested.
- The new drawing is compared with the normal one the first time it is used: for every part of a Lycanites Mobs model, and for the first part drawn by each Citadel model class or GeckoLib renderer. Several creatures can share one, such as the Ice and Fire dragons. The other parts use the same code and are not compared one by one, to keep the game fast. If something does not match, that creature, or all creatures of that library, are drawn as usual until the next start.
- Some creatures use their own way of drawing. They are left as they are.
- Works on its own with whichever of these mods you have. None of them is needed to start the game.
- Uses a little more memory to store the Lycanites Mobs models.
- OptiFine and shaders have not been tested.
- Unofficial add-on, not affiliated with these mods. It does not include any of their code or models.

## Building

The project does not use Gradle. On Windows, with PowerShell 7, a JDK (9 to 25) and Forge 1.16.5-36.2.42 already installed and started once:

```powershell
./build.ps1 -Lycanites "path\to\lycanitesmobs-1.16.5-2.3.3.3.jar" -Citadel "path\to\citadel-1.8.1-1.16.5.jar" -GeckoLib "path\to\geckolib-forge-1.16.5-3.0.106.jar"
```

If your game is not in the default CurseForge folder, add `-Libraries "path\to\libraries"`. The file is created in `build`.

The code uses SRG names such as `func_181670_b`, because it is compiled directly against the installed game.

## Reporting a bug

Open an issue with your Forge version, your mod list and the `logs/latest.log` file. Remove any private information from the log first.

## License

KneaXy Mod License 1.0. You can use the mod, read its code, change it for yourself, and include the original file in modpacks with credit. Please ask before sharing a modified version.

The source code is public, but this is **not** an open source license. See [LICENSE](LICENSE). Earlier commits of this repository were published under the MIT License.

Lycanites Mobs, Citadel and GeckoLib belong to their authors and are not included here.

Designed and tested by KneaXy, with code written by AI tools (Claude and Codex).
