"""Turns the screenshots of the game test into the images of the website and the README.

Usage: ./gradlew runClientGameTest && python tools/build_site_images.py   (needs Pillow)
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SHOTS = ROOT / "build/run/clientGameTest/screenshots"
SITE = ROOT / "site/img"
DOCS = ROOT / "docs"
ICONS = ROOT / "src/main/resources/assets/bevel/textures/gui/sprites"

# The name of each image, and the screenshot that it is made from.
IMAGES = {
    "title": "title", "pause": "pause", "inventory": "inventory", "chest": "chest", "recipe_book": "recipe_book",
    "creative": "creative_side_tab", "death": "death", "player_list": "player_list_some", "create_world": "create_world",
    "options": "options", "settings": "settings_video", "sounds": "settings_sounds",
}
# One letter per five by five grid.
LETTERS = {
    "B": ["####.", "#...#", "####.", "#...#", "####."],
    "E": ["#####", "#....", "####.", "#....", "#####"],
    "V": ["#...#", "#...#", "#...#", ".#.#.", "..#.."],
    "L": ["#....", "#....", "#....", "#....", "#####"],
}


def wordmark():
    """Chunky letters with a lit top edge and a green lower lip, drawn like the buttons in the mod."""
    image = Image.new("RGBA", (29, 7))
    for i, letter in enumerate("BEVEL"):
        for y, row in enumerate(LETTERS[letter]):
            for x, pixel in enumerate(row):
                if pixel == "#":
                    image.putpixel((i * 6 + x, y + 1), (60, 219, 126, 255))
                    image.putpixel((i * 6 + x, y), (228, 231, 239, 255))
    return image.resize((290 * 2, 70 * 2), Image.NEAREST)


def main():
    SITE.mkdir(parents=True, exist_ok=True)
    for name, shot in IMAGES.items():
        image = Image.open(SHOTS / f"{shot}.png").convert("RGB")
        image.save(DOCS / f"{name}.png", optimize=True)
        image.save(SITE / f"{name}.webp", quality=88, method=6)
    title = Image.open(SHOTS / "title.png").convert("RGB")
    title.crop((530, 0, 1280, 680)).save(SITE / "scene.webp", quality=88, method=6)
    title.resize((1200, 675)).crop((0, 22, 1200, 652)).save(SITE / "share.png", optimize=True)
    wordmark().save(SITE / "wordmark.png", optimize=True)
    icons = {"home": "settings/icon/credits", "menus": "settings/icon/packs", "settings": "settings/icon/other",
             "screens": "settings/icon/video", "packs": "settings/icon/language", "install": "settings/icon/telemetry"}
    for name, icon in icons.items():
        Image.open(ICONS / f"{icon}.png").convert("RGBA").resize((48, 48), Image.NEAREST).save(SITE / f"i_{name}.png", optimize=True)
    # A single letter of the wordmark on slate.
    favicon = Image.new("RGBA", (9, 9), (28, 30, 38, 255))
    favicon.alpha_composite(wordmark().resize((29, 7), Image.NEAREST).crop((0, 0, 5, 7)), (2, 1))
    favicon.resize((144, 144), Image.NEAREST).save(SITE / "icon.png", optimize=True)


if __name__ == "__main__":
    main()
