package io.github.dalexen.bevel;

import io.github.dalexen.bevel.mixin.OptionsSubScreenAccessor;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OnlineOptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * The strip of categories on the left of every settings screen, for going straight from one to another.
 *
 * <p>Its tabs are the buttons of the main options screen that the settings were opened from, whatever those are, so a
 * category that another mod adds there gets a tab too. Settings opened from anywhere else, such as the language button
 * on the title screen, have no such screen behind them and are shown without a rail.
 */
public final class SettingsRail {
	private static final int FULL_WIDTH = 112;
	/** On smaller screens the tabs are only icons, and on the smallest there is no rail at all. */
	private static final int ICON_WIDTH = 26;
	private static final int FULL_FROM = 420;
	private static final int ICONS_FROM = 346;
	private static final int TITLE_HEIGHT = 25;
	private static final int TAB_HEIGHT = 20;
	/** Settings can open further settings, such as Controls and then Key Binds. More levels than this do not exist. */
	private static final int DEEPEST = 6;

	/** The button on the main options screen that leads to each kind of settings screen. */
	private static final Map<Class<?>, String> CATEGORIES = Map.of(
		OnlineOptionsScreen.class, "options.online",
		SkinCustomizationScreen.class, "options.skinCustomisation",
		SoundOptionsScreen.class, "options.sounds",
		VideoSettingsScreen.class, "options.video",
		ControlsScreen.class, "options.controls",
		LanguageSelectScreen.class, "options.language",
		ChatOptionsScreen.class, "options.chat",
		AccessibilityOptionsScreen.class, "options.accessibility"
	);
	private static final Map<String, String> ICONS = Map.ofEntries(
		Map.entry("options.online", "online"),
		Map.entry("options.skinCustomisation", "skin"),
		Map.entry("options.sounds", "sounds"),
		Map.entry("options.video", "video"),
		Map.entry("options.controls", "controls"),
		Map.entry("options.language", "language"),
		Map.entry("options.chat", "chat"),
		Map.entry("options.resourcepack", "packs"),
		Map.entry("options.accessibility", "accessibility"),
		Map.entry("options.telemetry", "telemetry"),
		Map.entry("options.credits_and_attribution", "credits")
	);

	private SettingsRail() {
	}

	/** The main options screen this one was opened from, and the category on the way there. */
	private record Origin(OptionsScreen hub, Screen category) {
	}

	private static @Nullable Origin origin(final Screen screen) {
		Screen current = screen;
		for (int i = 0; i < DEEPEST && current instanceof OptionsSubScreen; i++) {
			Screen parent = ((OptionsSubScreenAccessor)current).bevel$lastScreen();
			if (parent instanceof OptionsScreen hub) {
				return categories(hub).isEmpty() ? null : new Origin(hub, current);
			}

			current = parent;
		}

		return null;
	}

	/** The buttons on the main options screen that open something. */
	public static List<AbstractButton> categories(final OptionsScreen hub) {
		return hub.children()
			.stream()
			.filter(AbstractButton.class::isInstance)
			.map(AbstractButton.class::cast)
			.filter(button -> !button.getMessage().equals(CommonComponents.GUI_DONE))
			.toList();
	}

	/** How much of the left side of a screen the rail takes up. Zero where there is none. */
	public static int width(final Screen screen) {
		if (screen.width < ICONS_FROM || origin(screen) == null) {
			return 0;
		}

		return screen.width < FULL_FROM ? ICON_WIDTH : FULL_WIDTH;
	}

	/** The icon for a category, or a cog for those that other mods add. */
	public static Identifier icon(final Component message) {
		return Identifier.fromNamespaceAndPath(Bevel.ID, "settings/icon/" + ICONS.getOrDefault(key(message), "other"));
	}

	/** Identifies a button by its translation key, which stays the same in every language. */
	private static String key(final Component message) {
		return message.getContents() instanceof TranslatableContents contents ? contents.getKey() : message.getString();
	}

	/** Draws the strip and puts the tabs in their place. Called before the widgets of the screen are drawn. */
	public static void extract(final GuiGraphicsExtractor graphics, final Screen screen) {
		if (!(screen instanceof OptionsSubScreen)) {
			return;
		}

		int width = width(screen);
		List<AbstractWidget> widgets = Screens.getWidgets(screen);
		List<SettingsTab> tabs = widgets.stream().filter(SettingsTab.class::isInstance).map(SettingsTab.class::cast).toList();
		if (width == 0) {
			tabs.forEach(tab -> tab.visible = false);
			return;
		}

		if (tabs.isEmpty()) {
			tabs = createTabs(screen);
			widgets.addAll(tabs);
		}

		boolean full = width == FULL_WIDTH;
		int height = Math.min(TAB_HEIGHT, (screen.height - TITLE_HEIGHT - 4) / Math.max(tabs.size(), 1));
		for (int i = 0; i < tabs.size(); i++) {
			tabs.get(i).visible = true;
			tabs.get(i).setRectangle(width, height, 0, TITLE_HEIGHT + i * height);
		}

		graphics.fill(0, 0, width, screen.height, Palette.alpha(Palette.INK, 0xD8));
		graphics.fill(width - 1, 0, width, screen.height, Palette.EDGE);
		if (full) {
			graphics.text(screen.getFont(), Component.translatable("options.title"), 9, 9, Palette.LIGHT);
		}
	}

	/** Makes one tab for each button on the main options screen, and marks the one that is open. */
	private static List<SettingsTab> createTabs(final Screen screen) {
		Origin origin = origin(screen);
		String selected = CATEGORIES.getOrDefault(origin.category.getClass(), "");
		return categories(origin.hub)
			.stream()
			.map(button -> {
				boolean current = key(button.getMessage()).equals(selected);
				SettingsTab tab = new SettingsTab(button.getMessage(), icon(button.getMessage()), current, input -> open(origin.hub, button.getMessage(), input));
				tab.active = button.active;
				return tab;
			})
			.toList();
	}

	/**
	 * Goes back to the main options screen the normal way, so that whatever is open saves its changes, and presses the
	 * button there.
	 */
	private static void open(final OptionsScreen hub, final Component message, final InputWithModifiers input) {
		Minecraft minecraft = Minecraft.getInstance();
		for (int i = 0; i < DEEPEST && minecraft.gui.screen() instanceof OptionsSubScreen screen; i++) {
			screen.onClose();
		}

		if (minecraft.gui.screen() == hub) {
			categories(hub).stream().filter(button -> button.getMessage().equals(message)).findFirst().ifPresent(button -> button.onPress(input));
		}
	}
}
