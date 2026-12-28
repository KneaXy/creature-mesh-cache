# Changelog

## 1.2.0

First public release.

- Settings that can be changed without restarting the game: turn the mod on or off, and choose creatures with `mod:mob` names and `*`.
- Works with in-game config screens such as Configured.
- Checks each model the first time it is used, and turns itself off instead of crashing if Lycanites Mobs has changed.
- Accepts every version of Lycanites Mobs for Minecraft 1.16.5.

## 1.1.0

Source code only.

- Keeps the model data of Lycanites Mobs creatures in memory instead of preparing it again for every frame.
- Calculates shared points only once and writes them straight into the game's drawing buffer.
- Falls back to the usual drawing method if something unusual is found.
