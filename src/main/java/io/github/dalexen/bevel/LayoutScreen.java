package io.github.dalexen.bevel;

import net.minecraft.client.gui.screens.Screen;

/** Implemented by the game's header and footer layout, to tell which screen it arranges. */
public interface LayoutScreen {
	/** The screen whose header, contents and footer this layout places. */
	Screen bevel$screen();
}
