package io.github.dalexen.bevel;

import io.github.dalexen.bevel.mixin.HudInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;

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
	private static boolean drawingHud;
	private static int barsX;
	private static int barsLift;
	private static long barsMovedAt;

	private ContainerSlide() {
	}

	/** Implemented by every container screen. The defaults are for screens that need nothing special. */
	public interface Sliding {
		void bevel$startFrame();

		/** Whether the real hotbar is the bottom row of this container. */
		boolean bevel$merged();

		int bevel$slideY();

		int bevel$barsLift();

		void bevel$extractFoot(GuiGraphicsExtractor graphics);

		void bevel$extractHotbarSlots(GuiGraphicsExtractor graphics);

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

	public static int offset(final long openedAt, final int rise) {
		float left = 1.0F - Mth.clamp((Util.getMillis() - openedAt) / RISE_MILLIS, 0.0F, 1.0F);
		return Math.round(Math.max(rise, 0) * left * left * left);
	}

	public static int currentX() {
		return currentX;
	}

	public static int currentY() {
		return currentY;
	}

	public static void setCurrent(final int x, final int y) {
		currentX = x;
		currentY = y;
	}

	public static int screenWidth() {
		return Minecraft.getInstance().getWindow().getGuiScaledWidth();
	}

	public static int screenHeight() {
		return Minecraft.getInstance().getWindow().getGuiScaledHeight();
	}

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

	public static int barsX() {
		return Math.round(barsX * barsLeft());
	}

	public static int barsLift() {
		return Math.round(barsLift * barsLeft());
	}
}
