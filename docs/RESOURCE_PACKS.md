# Bevel and resource packs

Resource packs always win. If a pack has its own version of a texture, you see the pack's version.

## What Bevel does when a pack changes something

| The pack replaces | What happens |
| --- | --- |
| A container, such as `gui/container/inventory.png` | It is shown exactly as drawn: not darkened, not widened, and with its slots where the texture has them |
| `gui/container/inventory.png` | Labels also stay dark, for a light panel |
| `gui/sprites/widget/button.png` or `slider.png` | The settings keep their new layout, but draw the pack's buttons and sliders |
| `texts/splashes.txt` | The pack's splashes are shown, with their colors and formatting, wrapped and scaled to fit |
| The font | Text is measured with the new font |

An empty `splashes.txt` leaves no gap below the logo.

## Restyling Bevel itself

A pack can also replace the textures that only Bevel has. They are in `assets/bevel/textures/gui/sprites`:

| Sprite | Size | What it is |
| --- | --- | --- |
| `settings/row`, `row_highlighted`, `row_disabled` | 32 x 20, stretched with a 3 pixel border | The background of a setting |
| `settings/switch_on`, `switch_off` | 20 x 10 | A switch |
| `settings/knob`, `knob_highlighted` | 5 x 7 | The handle of a slider |
| `settings/cycle`, `open` | 5 x 7 | The arrows on the right of a row |
| `settings/icon/*` | 12 x 12 | One icon per category |
| `player_list` | 16 x 16, stretched with a 3 pixel border | The panel behind the player list |
| `creative_tab_left`, `creative_tab_right` and `_selected` | 30 x 22 | The tabs beside the creative inventory |
| `death/heart_left`, `heart_right` | 39 x 33 | The two halves of the heart |

The slots in widened rows use the vanilla sprite `container/slot`.
