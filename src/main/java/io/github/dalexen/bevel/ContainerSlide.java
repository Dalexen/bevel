package io.github.dalexen.bevel;

import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/** The motion of a container rising out of the hotbar as it opens. */
public final class ContainerSlide {
	private static final float MILLIS = 260.0F;
	private static final int HOTBAR_HEIGHT = 22;
	/** How far below its resting place the container being drawn right now is. Zero when none is. */
	private static int current;

	private ContainerSlide() {
	}

	/** Implemented by every container screen. */
	public interface Sliding {
		int bevel$slideOffset();
	}

	/** @param top where the top of the container comes to rest */
	public static int offset(final long openedAt, final int screenHeight, final int top) {
		float left = 1.0F - Mth.clamp((Util.getMillis() - openedAt) / MILLIS, 0.0F, 1.0F);
		return Math.round(Math.max(screenHeight - HOTBAR_HEIGHT - top, 0) * left * left * left);
	}

	public static int current() {
		return current;
	}

	public static void setCurrent(final int offset) {
		current = offset;
	}
}
