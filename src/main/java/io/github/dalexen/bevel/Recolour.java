package io.github.dalexen.bevel;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

/**
 * Repaints the game's own light grey panels as dark slate while they load, so Bevel never has to ship a copy of
 * them. The same rules pick up panels from other mods. Textures from resource packs are left as their author
 * made them.
 */
public final class Recolour {
	private static final Identifier INVENTORY = Identifier.withDefaultNamespace("textures/gui/container/inventory.png");

	/** Grey levels in, slate colours out. Values in between are blended. */
	private static final int[] GREYS = ramp(
		0x00, 0x0B0C10, 0x37, 0x101116, 0x55, 0x16181F, 0x8B, 0x1C1E26, 0xC6, 0x2D313C, 0xDE, 0x343845, 0xFF, 0x4A5061
	);
	/** The parchment colours of the enchanting table, loom, stonecutter and anvil. */
	private static final int[] PARCHMENT = ramp(0x00, 0x0B0C10, 0x47, 0x16181F, 0x91, 0x3A3F4D, 0xD5, 0x565C6E, 0xFF, 0x8A92A6);
	/** The blue and pink that mark something as hovered. */
	private static final int[] HIGHLIGHT = ramp(0x00, 0x0B1712, 0x80, 0x1F5239, 0xA0, 0x2B7350, 0xFF, 0x8CF5B4);
	private static final int SLOT_ICON = 0x4E5466;

	private static final Identifier BUTTON = Identifier.withDefaultNamespace("textures/gui/sprites/widget/button.png");
	private static final Identifier SLIDER = Identifier.withDefaultNamespace("textures/gui/sprites/widget/slider.png");

	/** The id of the pack each texture came from. Emptied on every resource reload. */
	private static final Map<Identifier, String> SOURCES = new ConcurrentHashMap<>();

	private Recolour() {
	}

	/** Repaints a standalone texture, such as a container background. */
	public static void texture(final Identifier id, final String pack, final NativeImage image) {
		if (!ownedByGameOrMod(pack)) {
			return;
		}

		String path = id.getPath();
		boolean panel = "minecraft".equals(id.getNamespace())
			? path.startsWith("textures/gui/container/")
				|| path.equals("textures/gui/advancements/window.png")
				|| path.equals("textures/gui/recipe_book.png")
			: path.startsWith("textures/gui/") && looksLikePanel(image);
		if (panel) {
			boolean parchment = path.endsWith("/enchanting_table.png") || path.endsWith("/loom.png") || path.endsWith("/stonecutter.png");
			repaint(image, parchment, false, false, false);
		}
	}

	/** Repaints a sprite from the GUI atlas. */
	public static void sprite(final Identifier id, final String pack, final NativeImage image) {
		if (!ownedByGameOrMod(pack)) {
			return;
		}

		String path = id.getPath();
		if (!"minecraft".equals(id.getNamespace())) {
			if (looksLikePanel(image)) {
				repaint(image, false, false, false, path.endsWith("_highlighted"));
			}
		} else if (isPanelSprite(path)) {
			boolean parchment = path.startsWith("container/enchanting_table/enchantment_slot")
				|| path.startsWith("container/loom/")
				|| path.startsWith("container/stonecutter/")
				|| path.startsWith("container/anvil/text_field");
			boolean progress = path.endsWith("/burn_progress") || path.endsWith("/brew_progress") || path.endsWith("/bubbles");
			repaint(image, parchment, progress, path.startsWith("container/slot/"), path.contains("highlighted"));
		}
	}

	/** The text colour to use instead, for labels that were meant to sit on a light panel. */
	public static int label(final int colour) {
		return switch (colour) {
			case 0xFF404040 -> panelsAreDark() ? Palette.LIGHT : colour;
			case 0xFF685E4A -> panelsAreDark() ? Palette.MUTED : colour;
			case 0xFF342F25 -> panelsAreDark() ? Palette.FAINT : colour;
			default -> colour;
		};
	}

	/** False when a resource pack supplies its own inventory, in which case its labels must stay dark. */
	public static boolean panelsAreDark() {
		return isRepainted(INVENTORY);
	}

	/**
	 * Whether a container background is the game's own, repainted by Bevel. Only those are widened and get their slots
	 * moved apart, because the layout of a resource pack's artwork is not Bevel's to change.
	 */
	public static boolean isRepainted(final Identifier texture) {
		return ownedByGameOrMod(sourceOf(texture));
	}

	/**
	 * Whether buttons and sliders have Bevel's look. When a resource pack replaces either one, the settings screens keep
	 * their new layout but draw the pack's widgets.
	 */
	public static boolean hasOwnWidgets() {
		return sourceOf(BUTTON).equals(Bevel.ID) && sourceOf(SLIDER).equals(Bevel.ID);
	}

	/** The id of the pack a texture is loaded from, or an empty string if there is no such texture. */
	private static String sourceOf(final Identifier texture) {
		return SOURCES.computeIfAbsent(
			texture, id -> Minecraft.getInstance().getResourceManager().getResource(id).map(Resource::sourcePackId).orElse("")
		);
	}

	/** Called while resources reload, because the player may have switched resource packs. */
	public static void forgetPanels() {
		SOURCES.clear();
	}

	/** Whether a texture is one that Bevel should repaint: from the game or another mod, not from a resource pack. */
	private static boolean ownedByGameOrMod(final String pack) {
		return pack.equals("vanilla") || !pack.equals(Bevel.ID) && FabricLoader.getInstance().isModLoaded(pack);
	}

	/** Picks out the vanilla sprites that sit on panels, leaving alone those that have colours of their own. */
	private static boolean isPanelSprite(final String path) {
		if (path.startsWith("container/")) {
			return !path.startsWith("container/bundle/")
				&& !path.startsWith("container/villager/experience_bar")
				&& !path.startsWith("container/enchanting_table/level_")
				&& (!path.startsWith("container/cartography_table/") || path.endsWith("/error"));
		}

		return path.startsWith("recipe_book/")
			|| path.startsWith("advancements/")
			|| path.startsWith("popup/")
			|| path.startsWith("social_interactions/")
			|| path.startsWith("friends/background")
			|| path.equals("gamemode_switcher/slot")
			|| path.equals("statistics/header");
	}

	/** Whether a good part of the image uses the exact greys of a vanilla panel. */
	private static boolean looksLikePanel(final NativeImage image) {
		int opaque = 0;
		int panel = 0;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				int pixel = image.getPixel(x, y);
				if (pixel >>> 24 != 0) {
					opaque++;
					int rgb = pixel & 0xFFFFFF;
					if (rgb == 0xC6C6C6 || rgb == 0x8B8B8B) {
						panel++;
					}
				}
			}
		}

		return panel * 5 > opaque * 2;
	}

	/** Repaints every visible pixel of an image. The flags say which kinds of colour to expect in it. */
	private static void repaint(
		final NativeImage image, final boolean parchment, final boolean progress, final boolean slotIcon, final boolean highlighted
	) {
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				int pixel = image.getPixel(x, y);
				int alpha = pixel >>> 24;
				if (alpha != 0) {
					image.setPixel(x, y, alpha << 24 | repaint(pixel & 0xFFFFFF, parchment, progress, slotIcon, highlighted));
				}
			}
		}
	}

	/**
	 * Finds the new colour of a single pixel. Greys always change, other colours only if the image is known to use
	 * them.
	 */
	private static int repaint(final int rgb, final boolean parchment, final boolean progress, final boolean slotIcon, final boolean highlighted) {
		if (slotIcon) {
			return SLOT_ICON;
		}

		int r = rgb >> 16 & 0xFF;
		int g = rgb >> 8 & 0xFF;
		int b = rgb & 0xFF;
		int level = (r + g + b) / 3;
		if (Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) <= 12) {
			return progress && level >= 0xF0 ? Palette.ACCENT & 0xFFFFFF : GREYS[level];
		} else if (highlighted && b >= g + 8 && r < b + 40) {
			return HIGHLIGHT[level];
		} else {
			return parchment && r > g && g > b ? PARCHMENT[level] : rgb;
		}
	}

	/** Turns pairs of a grey level and a colour into a table of all 256 levels, blending between the pairs. */
	private static int[] ramp(final int... stops) {
		int[] ramp = new int[256];
		for (int i = 0; i + 3 < stops.length; i += 2) {
			int from = stops[i];
			int to = stops[i + 2];
			for (int level = from; level <= to; level++) {
				float t = (float)(level - from) / (to - from);
				int colour = 0;
				for (int shift = 0; shift <= 16; shift += 8) {
					int start = stops[i + 1] >> shift & 0xFF;
					int end = stops[i + 3] >> shift & 0xFF;
					colour |= Math.round(start + (end - start) * t) << shift;
				}

				ramp[level] = colour;
			}
		}

		return ramp;
	}
}
