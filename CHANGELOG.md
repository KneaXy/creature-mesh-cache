# Changelog

## 1.1.0

First public release.

- Keeps the model data of Lycanites Mobs creatures in memory instead of preparing it again for every frame.
- Calculates shared points only once and writes them straight into the game's drawing buffer.
- Falls back to the usual drawing method if something unusual is found.
