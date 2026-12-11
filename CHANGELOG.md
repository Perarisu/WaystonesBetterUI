## 0.3.0

- Show material-specific waystone sprites in the destination list and on the Diorama minimap and fullscreen map.
- Right-click a map waystone or choose Edit in a destination row to open the same editor. Save a personal icon to show it on both maps and in the list.
- Resource packs can add PNGs under `assets/<namespace>/textures/waypoint_icons/`. The picker searches icon names and resource paths.

## 0.2.0

- Click an activated waystone on the Diorama 0.13.0 fullscreen map to review the destination and fare. Escape returns to the same map view. Confirming travels through Waystones.
- Rest near an activated or global waystone to recover half a heart every two seconds. With default settings, the first recovery after taking damage takes seven seconds.

## 0.1.1

- Ported hanzo's destination browser for waystones and sharestones. Search by name, coordinates or dimension, star favourite destinations and drag to reorder them.
- Added nine interface translations and a bilingual Forge listing. Search for `Better UI` or `传送石碑` in the Mods screen.

## 0.1.0-dev

- Set up the standalone Minecraft 1.20.1 Forge project with Java 17.
- Declared Waystones and Balm as required dependencies for the client and server.
- Added optional client map declarations for Diorama, Xaero’s World Map, JourneyMap and FTB Chunks. The map interactions are planned for the first playable release.
