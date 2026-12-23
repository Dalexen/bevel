package io.github.dalexen.bevel;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;

/** Implemented by the screens whose menu lives in a {@link Sidebar}. */
public interface SidebarScreen {
	/** Moves the widgets of the screen into the panel. Called whenever they have been created anew. */
	void bevel$arrange(Font font, List<AbstractWidget> widgets);
}
