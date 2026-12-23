package io.github.dalexen.bevel;

import io.github.dalexen.bevel.mixin.HudInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;

/**
 * Containers grow out of the hotbar. The real hotbar stays where it is and becomes the bottom row of the container,
 * the panel rises from behind it, and the health, hunger and experience bars ride up on top of the panel.
 */
public final class ContainerSlide {
	public static final int HOTBAR_WIDTH = 182;
	public static final int HOTBAR_HEIGHT = 22;
	private static final float RISE_MILLIS = 260.0F;
	private static final float DROP_MILLIS = 140.0F;
	/** From the bottom of the screen to the top of the armour row, the health row and the experience bar. */
	private static final int ARMOUR_TOP = 49;
	private static final int HEALTH_TOP = 39;
	private static final int EXPERIENCE_TOP = 36;

	/** How far the container being drawn right now is from its resting place. Zero when none is. */
	private static int currentX;
	private static int currentY;
	/** The container whose panel is being drawn right now, if any. */
	private static @Nullable Sliding painting;
	private static boolean drawingHud;
	private static int barsX;
	private static int barsLift;
	private static long barsMovedAt;

	private ContainerSlide() {
	}

	/** Implemented by every container screen. The defaults are for screens that need nothing special. */
	public interface Sliding {
		/** Called before anything of the container is drawn, to put its slots and recipe book in place. */
		void bevel$startFrame();

		/** Whether the real hotbar is the bottom row of this container. */
		boolean bevel$merged();

		/** How far below its resting place the panel is right now. */
		int bevel$slideY();

		/** How far the health, hunger and experience bars have to move up to sit on top of the panel. */
		int bevel$barsLift();

		/** Draws the bottom edge of the panel, where it rests on the hotbar. */
		void bevel$extractFoot(GuiGraphicsExtractor graphics);

		/** How many pixels the panel reaches past each side of what the game thinks is its width. */
		int bevel$margin();

		/** Called after each piece of the panel's texture has been drawn, to widen it and space its slots out. */
		void bevel$widenPanel(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight);

		/** Draws the items in the hotbar, which belong to the container while it is open. */
		void bevel$extractHotbarSlots(GuiGraphicsExtractor graphics);

		/** How far right of its resting place the panel is right now, while the recipe book comes out or goes in. */
		default int bevel$slideX() {
			return 0;
		}

		/** How far right of the middle of the screen the panel comes to rest to make room for the recipe book. */
		default int bevel$panelShift() {
			return 0;
		}

		/** Moves the recipe book along. It waits until the panel is up. */
		default void bevel$moveBook(final boolean panelIsUp) {
		}

		/** How far up the recipe book reaches where there is only room for it in front of the panel. */
		default int bevel$bookLift() {
			return 0;
		}

		/** The height of anything that sticks out above the panel. */
		default int bevel$headroom() {
			return 0;
		}

		/** Finds a new place for a slot that would end up behind the hotbar. */
		default boolean bevel$rehome(final Slot slot) {
			return false;
		}
	}

	/** The distance left to rise, starting fast and slowing down towards the end. */
	public static int offset(final long openedAt, final int rise) {
		float left = 1.0F - Mth.clamp((Util.getMillis() - openedAt) / RISE_MILLIS, 0.0F, 1.0F);
		return Math.round(Math.max(rise, 0) * left * left * left);
	}

	/** How far sideways the screen being drawn is from its resting place. */
	public static int currentX() {
		return currentX;
	}

	/** How far down the screen being drawn is from its resting place. */
	public static int currentY() {
		return currentY;
	}

	/** Remembers the offset of the screen that is about to be drawn, for previews that ignore the pose. */
	public static void setCurrent(final int x, final int y) {
		currentX = x;
		currentY = y;
	}

	/** Marks the start or, with null, the end of a container drawing its panel. */
	public static void setPainting(final @Nullable Sliding container) {
		painting = container;
	}

	/** Passes a piece of panel texture on to the container that drew it. */
	public static void onPanelDrawn(
		final GuiGraphicsExtractor graphics, final Identifier texture, final int x, final int y, final float u, final float v,
		final int width, final int height, final int textureWidth, final int textureHeight
	) {
		Sliding container = painting;
		if (container != null) {
			// Widening draws more pieces of the same texture, which must not be widened in turn.
			painting = null;
			container.bevel$widenPanel(graphics, texture, x, y, u, v, width, height, textureWidth, textureHeight);
			painting = container;
		}
	}

	/** The real width in GUI pixels. A merged container believes in another one, see the mixin for containers. */
	public static int screenWidth() {
		return Minecraft.getInstance().getWindow().getGuiScaledWidth();
	}

	/** The real height in GUI pixels. */
	public static int screenHeight() {
		return Minecraft.getInstance().getWindow().getGuiScaledHeight();
	}

	/** The top of the hotbar, which is where every panel ends. */
	public static int hotbarTop() {
		return screenHeight() - HOTBAR_HEIGHT;
	}

	/** Beside the hotbar counts as outside the container, on it never does. */
	public static boolean clickedOutside(final boolean outsidePanel, final double x, final double y) {
		return y < hotbarTop() ? outsidePanel : Math.abs(x - screenWidth() / 2.0) > HOTBAR_WIDTH / 2.0;
	}

	/** Draws the hotbar and the bars above the shade, in place of the ones the HUD would draw under it. */
	public static void extractHud(final GuiGraphicsExtractor graphics, final Sliding container) {
		Minecraft minecraft = Minecraft.getInstance();
		barsX = container.bevel$slideX() + container.bevel$panelShift();
		barsLift = Mth.clamp(Math.max(container.bevel$barsLift(), container.bevel$bookLift()), 0, Math.max(graphics.guiHeight() - barsTop(minecraft), 0));
		barsMovedAt = Util.getMillis();
		drawingHud = true;
		try {
			((HudInvoker)minecraft.gui.hud).bevel$extractHotbarAndDecorations(graphics, minecraft.getDeltaTracker());
		} finally {
			drawingHud = false;
		}
	}

	/** How high the bars reach when no container lifts them. */
	private static int barsTop(final Minecraft minecraft) {
		if (!minecraft.gameMode.canHurtPlayer()) {
			return EXPERIENCE_TOP;
		}

		Player player = minecraft.player;
		boolean secondRow = player.getArmorValue() > 0 || player.getMaxHealth() + player.getAbsorptionAmount() > 20.0F || player.isUnderWater();
		return secondRow ? ARMOUR_TOP : HEALTH_TOP;
	}

	/** Whether the hotbar is being drawn as part of a container. */
	public static boolean drawingHud() {
		return drawingHud;
	}

	/** Whether the HUD should leave the hotbar out, because the open container draws it or because you are dead. */
	public static boolean hidesHudHotbar() {
		if (drawingHud) {
			return false;
		}

		Screen screen = Minecraft.getInstance().gui.screen();
		return screen instanceof DeathScreen || screen instanceof Sliding container && container.bevel$merged();
	}

	/** The bars drop back onto the hotbar when the container closes. */
	private static float barsLeft() {
		if (drawingHud) {
			return 1.0F;
		}

		float left = 1.0F - Mth.clamp((Util.getMillis() - barsMovedAt) / DROP_MILLIS, 0.0F, 1.0F);
		return left * left;
	}

	/** How far right the bars are drawn, to stay on top of a panel that made room for the recipe book. */
	public static int barsX() {
		return Math.round(barsX * barsLeft());
	}

	/** How far up the bars are drawn right now. */
	public static int barsLift() {
		return Math.round(barsLift * barsLeft());
	}
}
