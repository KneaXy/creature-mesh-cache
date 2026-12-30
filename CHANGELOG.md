# Changelog

## 1.3.1

- Fixed: creatures could be garbled if the drawing format changed during the game, as shader packs can do.
- Fixed: a settings file edited during the game could be replaced by the default values.
- Safer first comparison for GeckoLib creatures that draw parts in their own way.

## 1.3.0

- Also speeds up creatures made with Citadel (Alex's Mobs, Ice and Fire) and GeckoLib.
- Lycanites Mobs is now optional: the mod works with whichever of the three you have.
- The filter accepts creatures from all these mods, for example `alexsmobs:*`.
- The license is now the KneaXy Mod License 1.0.

## 1.2.0

- Settings that can be changed without restarting the game: turn the mod on or off, and choose creatures with `mod:mob` names and `*`.
- Works with in-game config screens such as Configured.
- Checks each model the first time it is used, and turns itself off instead of crashing if Lycanites Mobs has changed.
- Accepts every version of Lycanites Mobs for Minecraft 1.16.5.

## 1.1.0

Source code only.

- Keeps the model data of Lycanites Mobs creatures in memory instead of preparing it again for every frame.
- Calculates shared points only once and writes them straight into the game's drawing buffer.
- Falls back to the usual drawing method if something unusual is found.
