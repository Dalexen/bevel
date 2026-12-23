package io.github.dalexen.bevel;

/** The colours Bevel draws with, as opaque ARGB. The texture generator in tools/ uses the same values. */
public final class Palette {
	public static final int OUTLINE = 0xFF0B0C10;
	public static final int INK = 0xFF14161D;
	public static final int SHADOW = 0xFF16181F;
	public static final int WELL = 0xFF1C1E26;
	public static final int PANEL = 0xFF2D313C;
	public static final int EDGE = 0xFF565C6E;
	public static final int FAINT = 0xFF5A6072;
	public static final int MUTED = 0xFFA9B0C2;
	public static final int LIGHT = 0xFFE4E7EF;
	public static final int ACCENT = 0xFF3CDB7E;
	public static final int ACCENT_DARK = 0xFF1E8E4F;
	public static final int DANGER = 0xFFFF5D68;
	public static final int DANGER_DARK = 0xFF8E2531;

	private Palette() {
	}

	/** Replaces the alpha of a colour. */
	public static int alpha(final int colour, final int alpha) {
		return colour & 0xFFFFFF | alpha << 24;
	}

	/** Gives pure black a slate tint, keeping its alpha, and leaves every other colour alone. */
	public static int tintBlack(final int colour) {
		return (colour & 0xFFFFFF) == 0 && colour != 0 ? colour | INK & 0xFFFFFF : colour;
	}
}
