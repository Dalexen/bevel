package io.github.dalexen.bevel;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.resources.Identifier;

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
