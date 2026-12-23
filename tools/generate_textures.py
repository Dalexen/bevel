"""Draws every texture Bevel ships. All art here is original; nothing is read from the game.

Usage: python tools/generate_textures.py   (needs Pillow)
"""
import json
import random
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets"
GUI = ROOT / "minecraft/textures/gui"
SPRITES = GUI / "sprites"

OUTLINE = "0B0C10"
INK = "14161D"
WELL = "1C1E26"
PANEL = "2D313C"
RAISED = "3A3F4D"
EDGE = "565C6E"
MUTED = "9AA1B2"
LIGHT = "E4E7EF"
ACCENT = "3CDB7E"
ACCENT_LIGHT = "8CF5B4"
ACCENT_DARK = "1E8E4F"


def rgba(colour, alpha=255):
    return tuple(int(colour[i:i + 2], 16) for i in (0, 2, 4)) + (alpha,)


class Canvas:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.im = Image.new("RGBA", (w, h))

    def rect(self, x0, y0, x1, y1, colour, alpha=255):
        """Fills x0..x1, y0..y1, inclusive."""
        for y in range(max(y0, 0), min(y1, self.h - 1) + 1):
            for x in range(max(x0, 0), min(x1, self.w - 1) + 1):
                self.im.putpixel((x, y), rgba(colour, alpha))
        return self

    def ring(self, x0, y0, x1, y1, colour, alpha=255):
        self.rect(x0, y0, x1, y0, colour, alpha).rect(x0, y1, x1, y1, colour, alpha)
        return self.rect(x0, y0, x0, y1, colour, alpha).rect(x1, y0, x1, y1, colour, alpha)

    def notch(self, x0=0, y0=0, x1=None, y1=None):
        """Clears the four corner pixels, the pixel-art version of a rounded corner."""
        x1 = self.w - 1 if x1 is None else x1
        y1 = self.h - 1 if y1 is None else y1
        for x in (x0, x1):
            for y in (y0, y1):
                self.im.putpixel((x, y), (0, 0, 0, 0))
        return self

    def grain(self, x0, y0, x1, y1, amount=3, seed=7):
        """Faint horizontal streaks, so surfaces still feel like stone."""
        rng = random.Random(seed)
        for y in range(y0, y1 + 1):
            x = x0
            while x <= x1:
                run, delta = rng.randint(2, 9), rng.randint(-amount, amount)
                for i in range(x, min(x + run, x1 + 1)):
                    r, g, b, a = self.im.getpixel((i, y))
                    self.im.putpixel((i, y), (*(max(0, min(255, c + delta)) for c in (r, g, b)), a))
                x += run
        return self

    def art(self, x, y, rows, palette):
        for dy, row in enumerate(rows):
            for dx, key in enumerate(row):
                if key in palette:
                    self.im.putpixel((x + dx, y + dy), rgba(palette[key]))
        return self

    def save(self, name, border=None, base=SPRITES, **scaling):
        path = base / f"{name}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        self.im.save(path, optimize=True)
        if border is not None:
            meta = {"type": "nine_slice", "width": self.w, "height": self.h, "border": border, **scaling}
            Path(f"{path}.mcmeta").write_text(json.dumps({"gui": {"scaling": meta}}, indent=2) + "\n")


def slab(w, h, body, top, bottom, outline=OUTLINE, grain=3):
    """A raised key: outline, lit top edge, flat body and a two pixel lip at the bottom."""
    c = Canvas(w, h).rect(0, 0, w - 1, h - 1, outline).rect(1, 1, w - 2, h - 2, body)
    if grain:
        c.grain(1, 2, w - 2, h - 4, grain)
    return c.rect(1, 1, w - 2, 1, top).rect(1, h - 3, w - 2, h - 2, bottom).notch()


def well(w, h, fill=WELL, edge=PANEL, outline=OUTLINE, alpha=255):
    """A sunken field: dark on top, lit along the bottom."""
    c = Canvas(w, h).rect(0, 0, w - 1, h - 1, outline).rect(1, 1, w - 2, h - 2, fill, alpha)
    return c.rect(1, h - 2, w - 2, h - 2, edge, alpha).notch()


# Buttons -------------------------------------------------------------------
NORMAL = (RAISED, EDGE, "23262F")
HOVER = ("2F5C48", "7FE3A9", "1B3A2D")
DISABLED = ("1F222B", "292D38", "191B22")
for folder in ("widget", "friends"):
    slab(200, 20, *NORMAL).save(f"{folder}/button", 3)
    slab(200, 20, *HOVER, outline=ACCENT).save(f"{folder}/button_highlighted", 3)
    slab(200, 20, *DISABLED, grain=1).save(f"{folder}/button_disabled", 3)
slab(200, 20, "4A3A78", "8A72CE", "2E2450").save("widget/realms_button", 3)
slab(200, 20, "6A50B4", "BBA5FF", "3F3070", outline="BBA5FF").save("widget/realms_button_highlighted", 3)
slab(200, 20, *DISABLED, grain=1).save("widget/realms_button_disabled", 3)

# Sliders, fields and scroll bars -------------------------------------------
well(200, 20).save("widget/slider", 2)
well(200, 20, outline=ACCENT).save("widget/slider_highlighted", 2)
HANDLE_BORDER = {"left": 2, "top": 2, "right": 2, "bottom": 3}
slab(8, 20, "6B7288", MUTED, "434959", grain=0).save("widget/slider_handle", HANDLE_BORDER)
slab(8, 20, ACCENT, ACCENT_LIGHT, ACCENT_DARK, grain=0).save("widget/slider_handle_highlighted", HANDLE_BORDER)
well(200, 20, fill="101218", edge="1A1C24", outline=EDGE).save("widget/text_field", 2)
well(200, 20, fill="101218", edge="16271F", outline=ACCENT).save("widget/text_field_highlighted", 2)
Canvas(6, 32).rect(1, 0, 4, 31, EDGE).rect(1, 0, 1, 31, MUTED).rect(4, 0, 4, 31, "3F4453").save("widget/scroller", 1)
Canvas(6, 32).rect(1, 0, 4, 31, OUTLINE, 150).save("widget/scroller_background", 1)

# Check boxes, close and lock buttons ---------------------------------------
CHECK = [
    "..........",
    "........##",
    ".......###",
    "......###.",
    "##...###..",
    "###.###...",
    ".#####....",
    "..###.....",
    "...#......",
]
for state, outline in (("", EDGE), ("_highlighted", ACCENT_LIGHT)):
    well(20, 20, fill="101218", edge="1A1C24", outline=outline).save(f"widget/checkbox{state}")
    slab(20, 20, ACCENT, ACCENT_LIGHT, ACCENT_DARK, outline=OUTLINE if not state else LIGHT, grain=2) \
        .art(5, 6, CHECK, {"#": "0E3B21"}).art(5, 5, CHECK, {"#": "FFFFFF"}).save(f"widget/checkbox_selected{state}")

CROSS = ["#....#", "##..##", ".####.", "..##..", ".####.", "##..##", "#....#"]
slab(14, 14, *NORMAL, grain=0).art(4, 3, CROSS, {"#": LIGHT}).save("widget/cross_button")
slab(14, 14, "B23A48", "F08A94", "6E212B", outline="F08A94", grain=0).art(4, 3, CROSS, {"#": "FFFFFF"}) \
    .save("widget/cross_button_highlighted")

LOCK = ["..####..", ".#....#.", ".#....#.", "########", "########", "###oo###", "####o###", "########"]
OPEN = ["..####..", ".#....#.", ".#......", "########", "########", "###oo###", "####o###", "########"]
for name, shape in (("locked", LOCK), ("unlocked", OPEN)):
    for state, look, ink in (("", (NORMAL, OUTLINE), LIGHT), ("_highlighted", (HOVER, ACCENT), "FFFFFF"),
                             ("_disabled", (DISABLED, OUTLINE), "5A6072")):
        slab(20, 20, *look[0], outline=look[1]).art(6, 5, shape, {"#": ink, "o": OUTLINE}) \
            .save(f"widget/{name}_button{state}")

# Tabs ----------------------------------------------------------------------
TAB_BORDER = {"left": 2, "top": 2, "right": 2, "bottom": 0}


def tab(selected, hover):
    c = Canvas(130, 24)
    if selected:
        c.rect(0, 0, 129, 23, OUTLINE).rect(1, 2, 128, 23, PANEL, 170)
        return c.rect(1, 0, 128, 1, ACCENT_LIGHT if hover else ACCENT).notch(0, 0, 129, 0)
    c.rect(1, 4, 128, 21, WELL, 200).ring(1, 4, 128, 21, ACCENT if hover else PANEL)
    for x in (1, 128):
        c.im.putpixel((x, 4), (0, 0, 0, 0))
    return c.rect(0, 22, 129, 22, EDGE, 200).rect(0, 23, 129, 23, OUTLINE, 200)


for picked in (True, False):
    for hot in (True, False):
        name = "widget/tab" + ("_selected" if picked else "") + ("_highlighted" if hot else "")
        tab(picked, hot).save(name, TAB_BORDER)

# Full-screen backgrounds ---------------------------------------------------
for prefix, alpha in (("", 176), ("inworld_", 168)):
    Canvas(16, 16).rect(0, 0, 15, 15, INK, alpha).grain(0, 0, 15, 15, 2, 3).save(f"{prefix}menu_background", base=GUI)
    Canvas(16, 16).rect(0, 0, 15, 15, OUTLINE, 96).save(f"{prefix}menu_list_background", base=GUI)
    Canvas(32, 2).rect(0, 0, 31, 0, EDGE, 200).rect(0, 1, 31, 1, OUTLINE, 200).save(f"{prefix}header_separator", base=GUI)
    Canvas(32, 2).rect(0, 0, 31, 0, OUTLINE, 200).rect(0, 1, 31, 1, EDGE, 200).save(f"{prefix}footer_separator", base=GUI)
Canvas(16, 16).rect(0, 0, 15, 15, OUTLINE, 200).save("tab_header_background", base=GUI)

# Tooltips ------------------------------------------------------------------
Canvas(100, 100).rect(8, 8, 91, 91, OUTLINE, 245).rect(9, 9, 90, 90, INK, 242).notch(8, 8, 91, 91) \
    .save("tooltip/background", 9)
Canvas(100, 100).ring(9, 9, 90, 90, "454A59").rect(9, 9, 90, 9, ACCENT).save("tooltip/frame", 10, stretch_inner=True)

# Slots ---------------------------------------------------------------------
Canvas(18, 18).rect(0, 0, 17, 17, WELL).rect(0, 0, 17, 0, "101116").rect(0, 0, 0, 17, "101116") \
    .rect(1, 17, 17, 17, "474D5D").rect(17, 1, 17, 17, "474D5D").save("container/slot")
Canvas(24, 24).rect(4, 4, 19, 19, "2B7350", 150).save("container/slot_highlight_back", 4)
Canvas(24, 24).ring(3, 3, 20, 20, ACCENT).notch(3, 3, 20, 20).save("container/slot_highlight_front", 4)

# Hotbar --------------------------------------------------------------------


def hotbar_panel(c, x, y, slots):
    w = slots * 20 + 2
    c.rect(x, y, x + w - 1, y + 21, OUTLINE, 235).rect(x + 1, y + 1, x + w - 2, y + 20, PANEL, 225)
    c.rect(x + 1, y + 1, x + w - 2, y + 1, EDGE, 235)
    for i in range(slots):
        sx = x + 2 + i * 20
        c.rect(sx, y + 2, sx + 17, y + 19, INK, 205).rect(sx, y + 2, sx + 17, y + 2, OUTLINE, 215)
    return c.notch(x, y, x + w - 1, y + 21)


hotbar_panel(Canvas(182, 22), 0, 0, 9).save("hud/hotbar")
hotbar_panel(Canvas(29, 24), 0, 1, 1).save("hud/hotbar_offhand_left")
hotbar_panel(Canvas(29, 24), 7, 1, 1).save("hud/hotbar_offhand_right")
Canvas(24, 23).ring(0, 0, 23, 22, OUTLINE).ring(1, 1, 22, 21, ACCENT).ring(2, 2, 21, 20, ACCENT) \
    .rect(1, 1, 22, 1, ACCENT_LIGHT).rect(1, 21, 22, 21, ACCENT_DARK).ring(3, 3, 20, 19, OUTLINE, 160) \
    .notch().save("hud/hotbar_selection")

# Bars ----------------------------------------------------------------------


def bar(light, dark, name, alpha=255):
    c = Canvas(182, 5).rect(0, 0, 181, 4, OUTLINE, alpha).rect(1, 1, 180, 1, light, alpha).rect(1, 2, 180, 3, dark, alpha)
    c.notch().save(name)


bar("16181F", WELL, "hud/experience_bar_background", 230)
bar("C8FF8F", "80D92B", "hud/experience_bar_progress")
bar("16181F", WELL, "hud/jump_bar_background", 230)
bar("9FD0FF", "3F8CF0", "hud/jump_bar_progress")
bar("6B2A33", "4A1B22", "hud/jump_bar_cooldown")
Canvas(12, 5).rect(0, 0, 11, 4, OUTLINE, 230).rect(1, 1, 10, 3, WELL, 230).notch() \
    .save("hud/locator_bar_background", {"left": 5, "right": 5, "top": 1, "bottom": 1})
BOSS = {
    "pink": ("FFA0DC", "E8489F"), "blue": ("8FDCFF", "2FA0E8"), "red": ("FF9A8C", "E2412F"),
    "green": ("A0F5A0", "36C94A"), "yellow": ("FFF0A0", "EBC22C"), "purple": ("CDA8FF", "8A4FE8"),
    "white": ("FFFFFF", "C9CEDA"),
}
for name, (light, dark) in BOSS.items():
    bar(light, dark, f"boss_bar/{name}_progress")
    shade = "".join(f"{int(int(dark[i:i + 2], 16) * 0.22 + 14):02X}" for i in (0, 2, 4))
    bar(shade, shade, f"boss_bar/{name}_background", 235)
for count in (6, 10, 12, 20):
    for part in ("background", "progress"):
        c = Canvas(182, 5)
        for i in range(1, count):
            x = round(i * 182 / count)
            c.rect(x, 1, x, 3, OUTLINE, 200)
        c.save(f"boss_bar/notched_{count}_{part}")

# Status effect frames ------------------------------------------------------
for name, size in (("hud/effect_background", 24), ("container/inventory/effect_background", 32)):
    for suffix, edge in (("", "454A59"), ("_ambient", "2FB7C9")):
        c = Canvas(size, size).rect(0, 0, size - 1, size - 1, OUTLINE, 235).rect(1, 1, size - 2, size - 2, INK, 225)
        c.ring(1, 1, size - 2, size - 2, edge).notch().save(name + suffix)

# Toasts --------------------------------------------------------------------


def toast(w, h, stripe):
    c = Canvas(w, h).rect(0, 0, w - 1, h - 1, OUTLINE).rect(1, 1, w - 2, h - 2, INK).ring(1, 1, w - 2, h - 2, "343845")
    return c.rect(1, 1, 2, h - 2, stripe).notch()


toast(160, 32, "F2B632").save("toast/advancement")
toast(160, 32, ACCENT).save("toast/recipe")
toast(160, 32, "4FB3FF").save("toast/tutorial", 4)
toast(160, 32, "C38BFF").save("toast/now_playing", 4)
toast(160, 32, ACCENT).save("friends/toast_background")
system = toast(160, 64, "F2B632")
system.rect(7, 7, 10, 18, OUTLINE).rect(8, 8, 9, 17, "F2B632").rect(8, 8, 8, 17, "FFE08A")
system.rect(7, 20, 10, 23, OUTLINE).rect(8, 21, 9, 22, "F2B632")
system.save("toast/system", {"left": 17, "top": 30, "right": 4, "bottom": 4})

# Creative tabs that sit on the sides of the panel --------------------------
OWN = ROOT / "bevel/textures/gui/sprites"
for picked in (False, True):
    c = Canvas(30, 22).rect(0, 0, 29, 21, OUTLINE).rect(1, 1, 29, 20, PANEL if picked else "20232C")
    c.rect(1, 1, 29, 1, EDGE if picked else "343845").rect(1, 1, 1, 20, ACCENT if picked else "343845")
    for y in (0, 21):
        c.im.putpixel((0, y), (0, 0, 0, 0))
    suffix = "_selected" if picked else ""
    c.save("creative_tab_left" + suffix, base=OWN)
    c.im = c.im.transpose(Image.FLIP_LEFT_RIGHT)
    c.save("creative_tab_right" + suffix, base=OWN)

# Player list and connection bars -------------------------------------------
c = Canvas(16, 16).rect(0, 0, 15, 15, OUTLINE, 235).rect(1, 1, 14, 14, INK, 225).ring(1, 1, 14, 14, "343845")
c.rect(1, 1, 14, 1, EDGE).notch().save("player_list", 3, base=OWN)
for level, colour in enumerate(("E8394A", "F0803C", "F2B632", ACCENT, ACCENT), 1):
    c = Canvas(10, 8)
    for i in range(5):
        lit = i < level
        c.rect(i * 2, 6 - i, i * 2, 7, colour if lit else "454A59")
    c.save(f"icon/ping_{level}")
c = Canvas(10, 8)
for i in range(5):
    c.rect(i * 2, 6 - i, i * 2, 7, "454A59")
c.art(5, 0, ["r...r", ".r.r.", "..r..", ".r.r.", "r...r"], {"r": "E8394A"}).save("icon/ping_unknown")

# Settings ------------------------------------------------------------------
ROWS = {"row": ("262A34", "343845", OUTLINE), "row_highlighted": ("2B3A38", "3F6B57", ACCENT_DARK), "row_disabled": ("1C1E26", "23262F", OUTLINE)}
for name, (body, top, outline) in ROWS.items():
    c = Canvas(32, 20).rect(0, 0, 31, 19, outline).rect(1, 1, 30, 18, body).rect(1, 1, 30, 1, top).notch()
    c.save(f"settings/{name}", 3, base=OWN)
for name, track, knob_x in (("on", ACCENT_DARK, 10), ("off", "14161D", 0)):
    c = Canvas(20, 10).rect(0, 0, 19, 9, ACCENT if name == "on" else EDGE).rect(1, 1, 18, 8, track).notch()
    c.rect(knob_x, 0, knob_x + 9, 9, OUTLINE).rect(knob_x + 1, 1, knob_x + 8, 8, LIGHT if name == "on" else MUTED)
    c.rect(knob_x + 1, 7, knob_x + 8, 8, MUTED if name == "on" else "6B7183").notch().save(f"settings/switch_{name}", base=OWN)
for name, body, low in (("knob", LIGHT, MUTED), ("knob_highlighted", ACCENT_LIGHT, ACCENT)):
    Canvas(5, 7).rect(0, 0, 4, 6, OUTLINE).rect(1, 1, 3, 5, body).rect(1, 5, 3, 5, low).save(f"settings/{name}", base=OWN)
Canvas(5, 7).art(0, 0, ["..m..", ".mmm.", ".....", ".....", ".....", ".mmm.", "..m.."], {"m": MUTED}).save("settings/cycle", base=OWN)
Canvas(5, 7).art(0, 0, [".m...", ".mm..", "..mm.", "...m.", "..mm.", ".mm..", ".m..."], {"m": MUTED}).save("settings/open", base=OWN)

# One 12 pixel icon per category: w is light, m is grey, g is green, d is dark.
ICONS = {
    "online": ["............", "....wwww....", "..wwmggmww..", "..wggggmmw..", ".wmgggmmmmw.", ".wmmggmmggw.", ".wmmmgmgggw.", ".wmmmmmmggw.", "..wmggmmmw..", "..wwmggmww..", "....wwww....", "............"],
    "skin": ["....wwww....", "....wwww....", "....mwwm....", "....wwww....", "..gggggggg..", "..gggggggg..", "..w.gggg.w..", "..w.gggg.w..", "....mmmm....", "....m..m....", "....m..m....", "....m..m...."],
    "sounds": ["............", ".....w...g..", "....ww....g.", "...www.g..g.", ".wwwww..g.g.", ".wwwww..g.g.", ".wmmmm..g.g.", ".wmmmm..g.g.", "...mmm.g..g.", "....mm....g.", ".....m...g..", "............"],
    "video": ["............", "wwwwwwwwwwww", "wddddddddddw", "wdddddddgddw", "wddddddgggdw", "wddgddgggggw", "wdggggggggdw", "wgggggggggdw", "wwwwwwwwwwww", ".....mm.....", "...mmmmmm...", "............"],
    "controls": ["............", "............", "..www..www..", ".wwwwwwwwww.", ".wwdwwwwgww.", "wwdddwwgwgww", "wwwdwwwwgwww", "wwwwwwwwwwww", "wwwm....mwww", ".wm......mw.", "............", "............"],
    "language": ["............", ".wwwwwww....", ".wdddddw....", ".wddwddw....", ".wdwdwdwgggg", ".wdwwwdwgddg", ".wdwdwdwgdgg", ".wwwwwwwgddg", "...w.gdgdgdg", "..w..ggggggg", ".........g..", "..........g."],
    "chat": ["............", ".wwwwwwwwww.", "wwwwwwwwwwww", "wwggggggggww", "wwwwwwwwwwww", "wwgggggwwwww", "wwwwwwwwwwww", ".wwwwwwwwww.", "...www......", "...ww.......", "...w........", "............"],
    "packs": ["............", ".....ww.....", "...wwwwww...", ".wwwwwwwwww.", "...wwwwww...", ".m...ww...m.", ".mmm....mmm.", "...mmmmmm...", ".g...mm...g.", ".ggg....ggg.", "...gggggg...", ".....gg....."],
    "accessibility": ["....wwww....", "..wwddddww..", ".wdddggdddw.", ".wdddggdddw.", "wdggddddggdw", "wddggggggddw", "wddddggddddw", "wddddggddddw", ".wddgddgddw.", ".wdggddggdw.", "..wwddddww..", "....wwww...."],
    "telemetry": ["............", ".........gg.", ".........gg.", ".........gg.", ".....ww..gg.", ".....ww..gg.", ".....ww..gg.", ".mm..ww..gg.", ".mm..ww..gg.", ".mm..ww..gg.", "............", "mmmmmmmmmmmm"],
    "credits": [".....ww.....", ".....ww.....", "....wwww....", "....wwww....", "wwwwwwwwwwww", ".wwwwwwwwww.", "..wwwwwwww..", "...wwwwww...", "...wwwwww...", "..wwwmmwww..", "..wmm..mmw..", ".mm......mm."],
    "other": ["............", ".....ww.....", ".ww.wwww.ww.", ".wwwwwwwwww.", "..www..www..", ".wwd....dww.", ".www....www.", "..www..www..", ".wwwwwwwwww.", ".mm.wwww.mm.", ".....mm.....", "............"],
}
for name, rows in ICONS.items():
    assert len(rows) == 12 and all(len(row) == 12 for row in rows), name
    Canvas(12, 12).art(0, 0, rows, {"w": LIGHT, "m": MUTED, "g": ACCENT, "d": WELL}).save(f"settings/icon/{name}", base=OWN)

# The heart on the death screen, in two halves ------------------------------
HEART = [
    "..ooo...ooo..",
    ".orrro.orrro.",
    "orwwrrorrrrro",
    "orwrrrrrrrrdo",
    "orrrrrrrrrrdo",
    ".orrrrrrrrdo.",
    "..orrrrrrdo..",
    "...orrrrdo...",
    "....orrdo....",
    ".....odo.....",
    "......o......",
]
CRACK = [6, 7, 6, 5, 6, 7, 6, 5, 6, 6, 6]
RED = {"o": OUTLINE, "r": "E8394A", "w": "FFC2C6", "d": "9E2233"}
for side, keep in (("left", lambda x, crack: x < crack), ("right", lambda x, crack: x >= crack)):
    rows = ["".join(k if keep(x, crack) else "." for x, k in enumerate(row)) for row, crack in zip(HEART, CRACK)]
    Canvas(13, 11).art(0, 0, rows, RED).save(f"death/heart_{side}", base=OWN)

# Mod icon ------------------------------------------------------------------
icon = Canvas(32, 32)
icon.rect(0, 0, 31, 31, OUTLINE).rect(1, 1, 30, 30, PANEL).grain(1, 1, 30, 30, 4).ring(1, 1, 30, 30, EDGE).notch()
icon.rect(4, 5, 27, 12, ACCENT_LIGHT).rect(4, 6, 27, 12, ACCENT).rect(4, 11, 27, 12, ACCENT_DARK)
for top in (15, 22):
    icon.rect(4, top, 27, top + 4, MUTED).rect(4, top + 1, 27, top + 4, "6B7288").rect(4, top + 4, 27, top + 4, "434959")
icon.im = icon.im.resize((256, 256), Image.NEAREST)
icon.save("icon", base=ROOT / "bevel")
