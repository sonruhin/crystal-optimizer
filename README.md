# Crystal Optimizer  -  Made by SONRUHIN
Fabric client mod for Minecraft 1.21.11 (Java 21). Build with Gradle (`./gradlew build`), the jar ends up in `build/libs`.

Open the menu with **Right Shift** (rebind: Options > Controls > Key Binds > Crystal Optimizer).

| Tab | What it does |
|-----|--------------|
| Speeds | Master ON/OFF switch for all speeds, **Optimize Mode** (one-click max cPvP setup) and 8 independent speed sliders (0% = vanilla, 100% = no client delay). Hover a slider and use the mouse wheel (Shift x5, Ctrl x10). |
| Sounds | Mute / volume (0-200%) / custom .ogg or .wav per sound group. Drop a file on the window while hovering a block, or put it in `.minecraft/config/crystalpvp/sounds`. |
| Inspector | Armor analysis. The side panel shows a 3D model (drag to rotate, size adjustable) and a tooltip when hovering head / chest / legs / feet. |
| Presets | Create, rename, save, load, delete profiles. Big cPvP item palette (incl. spears and copper gear), visual inventory layout, Auto Sort, Drop Extras, Arrange Now, JSON export / import (clipboard + `config/crystalpvp/presets`). |
| Textures | Lists the packs in `.minecraft/resourcepacks` and switches them on/off with one click. The folder is rescanned every 2 seconds, so packs dropped in while playing show up without a restart. |
| Updates | Checks your GitHub repo (Settings > Update Repo, optional Token for a private repo), downloads the newest release jar into `mods/` and replaces the old one. Restart Minecraft afterwards. |
| Settings | 30 theme colors + **custom hue/saturation color**, Theme Shade, UI Style (Default / **Liquid Glass** iOS 26 / Matte / Metallic), **Animation Smoothness** (Normal / Smooth / Ultra Smooth), Explosion Optimizer, Performance Mode, menu opacity, sharp corners, 3D model, inventory options, Update Repo / Token. |

UI styles: **Liquid Glass** is the iOS 26 look - translucent accent-tinted glass, a glossy top sheen, a luminous rim and a soft refraction band, with rounded corners that stay rounded even when Sharp Corners is on.

**Optimize Mode**: top of the Speeds tab (and `/pvpopt optimize`) sets every speed to 100%, turns the master switch on and the Explosion Optimizer on.

**Master Speed Switch**: top of the Speeds tab. OFF = every speed delay is vanilla, the sliders are kept.

**Updates**: the repo is preset to `sonruhin/crystal-optimizer` (change it any time in Settings > Update Repo; a full `https://github.com/owner/repo` link also works). Because the repo is private, paste a GitHub token with repo read access into Update Token (click the field to type, right click to paste). A release with the built `.jar` attached is then found by the Updates tab (or `/pvpopt update`), and Install writes it to `mods/` and deletes the older Crystal Optimizer jar.

**Drop Extras**: in the Presets tab, turning **Drop: ON** makes **Load** (activating a preset), **Arrange Now**, and **Auto Sort** throw away whole stacks that the active preset does not use. Turning **Drop: OFF** disables dropping. An empty preset never drops anything.

Search box (top right) filters every setting. "Reset All" resets settings (presets are kept). Everything is saved instantly to `config/crystalpvp.json`.

Extra keybinds (Controls menu): *Arrangement Inventory* applies the active preset layout with one key press, *Toggle Explosion Optimizer* switches the explosion optimizer.

Client commands: `/pvpopt` opens the menu, `/pvpopt optimize` applies Optimize Mode, `/pvpopt explosion` toggles the explosion optimizer, `/pvpopt update` checks GitHub.
