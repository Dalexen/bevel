package io.github.dalexen.bevel;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.resources.Identifier;

/**
 * The entry point. Almost everything Bevel does is in the mixins, which need no setting up. All that happens here is
 * asking to be told when a screen opens, so that menus can be moved into the {@link Sidebar}.
 */
public class Bevel implements ClientModInitializer {
	public static final String ID = "bevel";
	private static final Identifier ARRANGE = Identifier.fromNamespaceAndPath(ID, "arrange");

	@Override
	public void onInitializeClient() {
		// Runs after other mods have added their buttons, so those move into the sidebar too.
		ScreenEvents.AFTER_INIT.addPhaseOrdering(Event.DEFAULT_PHASE, ARRANGE);
		ScreenEvents.AFTER_INIT.register(ARRANGE, (minecraft, screen, width, height) -> {
			if (screen instanceof SidebarScreen sidebar) {
				sidebar.bevel$arrange(minecraft.font, Screens.getWidgets(screen));
			}
		});
	}
}
