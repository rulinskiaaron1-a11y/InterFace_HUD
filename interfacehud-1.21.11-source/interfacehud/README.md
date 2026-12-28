# InterFace HUD (Fabric, Minecraft 1.21.11)

**Status: source only. It has not been compiled against Minecraft or run in game.**

## Players need
Minecraft 1.21.11, Fabric Loader 0.18.1+, Fabric API for 1.21.11, Java 21.

## Build without installing tools
Upload this folder to a GitHub repository (include the hidden `.github` folder),
open Actions, run "build", and download `interfacehud-jar`.

## Build locally
1. Install JDK 21 and Gradle 9.2.1.
2. In this folder run `gradle wrapper`, then `./gradlew build` (Windows: `gradlew.bat build`).
3. The jar is `build/libs/interfacehud-1.0.0.jar` (not the `-sources` jar).
For development, open the folder in IntelliJ IDEA; `./gradlew runClient` starts the game.

## Install
Install Fabric Loader for 1.21.11, then put the InterFace HUD and Fabric API jars in `.minecraft/mods`.

## Use
Press L. Click `+`, then press a key or mouse button. Click a teal chip to remove it.
The grey chip is the vanilla key (change it in Minecraft's Controls menu).
Saved in `config/interfacehud.json`.

## Limits
- Scroll wheel directions and Escape cannot be assigned.
- Mods that read the keyboard or mouse directly, not through keybinds, ignore extra keys.
- Actions Minecraft checks only from keyboard events (such as screenshot) ignore extra mouse buttons.
- Combos such as F3+key may not work with extra keys.
- A key used by several actions triggers all of them.
- Advancements also defaults to L; rebind one of the two to use both.

## Test checklist
1. Add F and G to hotbar slot 5; both select it, and 5 still does.
2. Add R to Attack; hold it to mine, release to stop.
3. Hold Right Mouse and the extra Use key, release one: use continues.
4. Check Minecraft's Controls menu shows only original keys.
5. Restart and confirm bindings remain.
6. Try toggle sneak, inventory hotbar swap, and a modded keybind.
