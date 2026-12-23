# Bevel

A client-side Fabric mod that redesigns the whole Minecraft 26.3 interface. It is still blocky, still uses the Minecraft font and still has chunky pixel edges, but in dark slate with an emerald accent, new menu layouts and smooth motion.

![Title screen](docs/title.png)

| | |
| --- | --- |
| ![Pause menu](docs/pause.png) | ![Inventory](docs/inventory.png) |
| ![Creative inventory](docs/creative.png) | ![Death screen](docs/death.png) |
| ![Recipe book](docs/recipe_book.png) | ![Create a world](docs/create_world.png) |
| ![Player list](docs/player_list.png) | ![Chest](docs/chest.png) |

## What changes

- **Title screen and pause menu:** the menu is docked in a panel on the left that slides in, so the panorama or your world stays in view. The small icon buttons sit in a dock at the foot of the panel, and the player reporting button is gone from the pause menu.
- **Buttons, sliders, tabs, text fields and check boxes:** new pixel art. Buttons fade when you point at them, and sliders fill up to the handle.
- **Containers:** your inventory, chests, crafting tables, anvils, looms and the rest grow out of the hotbar. The real hotbar never moves and becomes the bottom row, while health, armor, hunger and experience ride up on top. Names are centered, and everything is dark with light labels, green progress arrows and an outlined slot under the pointer.
- **Recipe book:** slides out from behind the panel once the panel is up, with its tabs on top.
- **Creative inventory:** the bottom tabs are now on the sides, and the bin is at the end of the last inventory row.
- **Death screen:** a breaking heart, a large title and the buttons side by side.
- **Player list:** one framed panel below the boss bars, with a player count, connection bars in Bevel's colors and your own row marked.
- **HUD:** new hotbar with a selector that glides between slots, plus new experience, boss, jump and locator bars and effect icons.
- **Everything else:** tooltips, toasts, lists, chat, scoreboard, advancements, recipe book and loading screens.

## Good to know

- Resource packs win. If a pack has its own version of a texture, you see the pack's version.
- Containers from other mods turn dark too if they use Minecraft's standard grey panel. Buttons that other mods add to the title screen or pause menu move into the side panel.
- Containers from other mods grow out of the hotbar too if your hotbar is their bottom row. Any others open where they normally would.
- There are no settings. To go back to the normal interface, remove the mod.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.20.1 or newer for Minecraft 26.3.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) for 26.3 in your `mods` folder.
3. Download the `bevel` jar from the [releases page](https://github.com/Dalexen/bevel/releases) and put it in the same folder.

Servers do not need the mod.

## Build

You need Java 25 or newer.

```bash
./gradlew build
```

The mod is saved in `build/libs`.

To open the redesigned screens in the real game, check them and save screenshots to `build/run/clientGameTest/screenshots`:

```bash
./gradlew runClientGameTest
```

## How it works

The textures in `src/main/resources/assets` are original and drawn by [`tools/generate_textures.py`](tools/generate_textures.py). Container backgrounds are not included: Bevel recolours the game's own copies in memory while they load (see [`Recolour.java`](src/main/java/io/github/dalexen/bevel/Recolour.java)), so no Mojang textures are redistributed here.

## License

[MIT](LICENSE). Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
