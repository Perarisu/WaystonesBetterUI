## 0.5.0

- Allow clients to join servers running only Waystones and Balm. Map travel, public name permission checks and rest require the add-on on both sides. Single-player includes all features.
- Use vanilla Regeneration II and one-tick Saturation I pulses within eight blocks of an activated or global waystone. A green particle ring marks the boundary. Overlapping stones do not stack.
- Replace direct healing and food settings with regeneration level and saturation interval. Configure particle visibility, density, distance and effect icons on the client.

## 0.4.2

- Resolve all eight Cataclysm Dimension names from the mod's biome translations when no explicit dimension labels exist. Also recognize matching `dimension_type` translations. Full dimension IDs remain searchable.

## 0.4.1

- Set waystone and sharestone icons into recessed gray-blue slots in destination rows, drag previews, the editor, the icon picker preview and travel dialogs. The artwork keeps its original size. Map markers and click targets are unchanged.

## 0.4.0

- Rebuilt the waystone and sharestone browser, action menu, forget dialog, editor, icon picker and both travel dialogs with a shared gray-blue OreUI theme. Selected tabs, current locations, raised actions, icon buttons and text fields now have distinct shapes and states.
- Release a button outside its bounds to cancel. The browser remembers each tab's dimension and scroll position. Returning from an action menu restores focus to its trigger.
- Drag scrollbars without jumping, navigate the icon grid with the keyboard, and review long destinations and fares separately. Travel rules and map markers are unchanged.

## 0.3.4

- Narrowed the outline on Diorama’s fullscreen map to two GUI pixels. One pixel shows outside the waystone and one sits beneath the artwork. Click targets and label spacing follow the slimmer outline.

## 0.3.3

- Redrew all six 16×16 waystone icons with distinct carvings, shaded caps and stepped bases. All variants share a six-pixel shaft and the same silhouette.
- Moved the colored outline behind the artwork on Diorama’s fullscreen map. Two GUI pixels show outside the icon and one sits under its edge, preserving fine strokes and the original colors of opaque pixels.

## 0.3.2

- Removed the white hover and selection outlines from waystone controls. Background colors now indicate hover, keyboard focus and selection.
- Reduced the base size of waystone icons on Diorama’s fullscreen map from 40 to 24 GUI pixels (60% of the previous size). Icons scale with the map’s waypoint size setting.
- Closed gaps between map icons and their outlines. Each waystone keeps its stable random color. The outline extends one GUI pixel inward and one outward from the previous stroke, for a total width of three GUI pixels.

## 0.3.1

- Reworked the waystone and sharestone lists, menus, editor, icon picker and travel dialogs in a Bedrock-inspired OreUI style with the original gray and blue palette. Nearest and named inventory destinations use the same travel dialog.
- Fixed text input and keyboard focus. Edit a public name when nearby and authorized, or save a personal alias. Owner-restricted servers check permission before enabling a public rename.
- Search loaded PNG textures by filename, resource path or translated name. The picker skips invalid resource paths during loading.
- Diorama 0.13.0 now hides out-of-view minimap waystones. Fullscreen icons are 2.5 times larger and have a stable, individually colored one-pixel outline. Labels avoid nearby icons and clicks follow the displayed size.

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
