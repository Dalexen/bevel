# How Bevel works

This is a tour of the code for anyone who wants to change it. Every class and method also has its own comment.

## Where things are

| Path | What is in it |
| --- | --- |
| `src/main/java/.../bevel` | Layout, colors and drawing |
| `src/main/java/.../bevel/mixin` | Hooks into the game, one class per game class |
| `src/main/resources/bevel.mixins.json` | The list of mixins. One that is not listed does nothing |
| `src/main/resources/bevel.accesswidener` | The few private game members that Bevel needs |
| `src/main/resources/assets` | Textures, all drawn by `tools/generate_textures.py` |
| `src/gametest` | A test that plays through every screen in the real game |
| `site` | The website |

Mixins stay small. They find the right moment in the game's code and hand over to a class in the main package.

## Containers

This is the largest part. The goal is that the real hotbar never moves and is the bottom row of whatever is open.

1. **Finding the hotbar.** `AbstractContainerScreenMixin` looks for the lowest row of nine slots that belong to the player. If something else would end up behind the hotbar, the container is left alone. That keeps unusual containers from other mods working.
2. **Moving the panel.** Most container screens work out their own position from the size of the screen, some of them again every frame. So instead of moving them, Bevel tells them a screen size whose middle is where they belong. That is why `this.height` in a container is not the real height, and why `ContainerSlide.screenHeight()` exists.
3. **Widening.** Vanilla panels are 176 pixels wide and the hotbar is 182. When a panel's texture has been drawn, `bevel$widenPanel` draws both of its edges again three pixels further out. The slots in the player's rows, and in chests, are 18 pixels apart, so they are drawn again 20 pixels apart, which puts every column exactly above a hotbar slot.
4. **Moving the slots.** `HomeSlot` remembers where the menu wanted each slot. `bevel$placeSlots` sets where it is now. Drawing and clicking both use that position, so they cannot disagree.
5. **Drawing order.** `ScreenMixin` draws the shade, then the panel, cut off where the hotbar begins, then the bottom edge, the hotbar and the bars, and last the contents of the panel.
6. **Motion.** The whole screen is moved with the pose. Player, book and banner previews ignore the pose, so `GuiGraphicsExtractorMixin` moves those by hand.

The trading and creative screens are wider than the hotbar to begin with, so they keep their own width and spacing.

## Settings

- **Rail.** `SettingsRail` builds its tabs from the buttons on the main options screen, so a category from another mod gets a tab too. Pressing a tab closes the current screen the normal way, which saves its changes, and then presses the matching button. `HeaderAndFooterLayoutMixin` and `AbstractSelectionListMixin` make room for the rail.
- **Rows.** The game gives a widget one finished message, such as "VSync: ON". `SettingRow.Text` takes the name and value out of the translation, which works in every language. "ON" and "OFF" become a switch.
- **Which look to use.** Every widget has a `SettingStyle`. Rows and tiles are only used on settings screens.

On narrow screens the rail shrinks to icons, and on the narrowest it disappears.

## Splash text

`SplashText` tries one, two and three lines, and keeps the one that leaves the text largest. It measures with the current font every time, because a resource pack can change the font, the splashes and their formatting.

## Colors and resource packs

`Recolour` repaints the game's gray panels in memory while they load. It checks which pack each texture came from and leaves those from resource packs alone. See [RESOURCE_PACKS.md](RESOURCE_PACKS.md).

## Testing

```bash
./gradlew runClientGameTest
```

This starts the real game, opens every screen, clicks through them and saves screenshots to `build/run/clientGameTest/screenshots`. It fails if, for example, a slot is not above its hotbar column, a button leaves the screen, two buttons overlap, a settings tab opens the wrong screen, or a splash does not fit. It takes about three minutes.

## Changing a texture

Edit `tools/generate_textures.py` and run it with Python and Pillow. Do not edit the images, because the next run replaces them.
