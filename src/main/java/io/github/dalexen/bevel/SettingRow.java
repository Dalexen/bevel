package io.github.dalexen.bevel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * Draws the inside of a setting: its name on the left and its value on the right.
 *
 * <p>The game gives a widget one finished message, such as "VSync: ON". That message is a translation with the name and
 * the value as its arguments, so both can be taken out again in any language, and for settings that other mods add. A
 * message that is built any other way is shown whole.
 */
public final class SettingRow {
	public static final Identifier BACKGROUND = sprite("row");
	public static final Identifier BACKGROUND_HIGHLIGHTED = sprite("row_highlighted");
	public static final Identifier BACKGROUND_DISABLED = sprite("row_disabled");
	private static final Identifier SWITCH_ON = sprite("switch_on");
	private static final Identifier SWITCH_OFF = sprite("switch_off");
	private static final Identifier CYCLE = sprite("cycle");
	private static final Identifier OPEN = sprite("open");
	private static final Identifier KNOB = sprite("knob");
	private static final Identifier KNOB_HIGHLIGHTED = sprite("knob_highlighted");
	private static final int PADDING = 7;
	private static final int GAP = 8;
	private static final int ICON = 12;
	private static final int SWITCH_WIDTH = 20;
	private static final int SWITCH_HEIGHT = 10;
	private static final int ARROW_WIDTH = 5;
	private static final int ARROW_HEIGHT = 7;
	private static final int KNOB_WIDTH = 5;
	private static final int KNOB_HEIGHT = 7;

	private SettingRow() {
	}

	/** The id of one of Bevel's own settings sprites. */
	private static Identifier sprite(final String name) {
		return Identifier.fromNamespaceAndPath(Bevel.ID, "settings/" + name);
	}

	/** The name of a setting and what it is set to. The value is null for a button that opens something. */
	public record Text(Component name, @Nullable Component value) {
		/** Takes a message apart into its name and value, or keeps it whole if it is not made of the two. */
		public static Text of(final Component message) {
			if (message.getContents() instanceof TranslatableContents contents && contents.getArgs().length == 2) {
				Component name = component(contents.getArgs()[0]);
				Component value = component(contents.getArgs()[1]);
				switch (contents.getKey()) {
					case "options.generic_value":
						return new Text(name, value);
					case "options.percent_value":
						return new Text(name, Component.empty().append(value).append("%"));
					case "options.percent_add_value":
						return new Text(name, Component.literal("+").append(value).append("%"));
					case "options.pixel_value":
						return new Text(name, Component.empty().append(value).append("px"));
					default:
				}
			}

			return new Text(message, null);
		}

		/** Arguments of a translation can be text, numbers or components. */
		private static Component component(final Object argument) {
			return argument instanceof Component component ? component : Component.literal(String.valueOf(argument));
		}
	}

	/** Draws the name and value of a button, over a background that is already there. */
	public static void extractButton(final GuiGraphicsExtractor graphics, final AbstractWidget button, final @Nullable Identifier icon) {
		Text text = Text.of(button.getMessage());
		int right = button.getRight() - PADDING;
		int middle = button.getY() + button.getHeight() / 2;
		if (text.value != null && (text.value.equals(CommonComponents.OPTION_ON) || text.value.equals(CommonComponents.OPTION_OFF))) {
			boolean on = text.value.equals(CommonComponents.OPTION_ON);
			right -= SWITCH_WIDTH;
			graphics.blitSprite(
				RenderPipelines.GUI_TEXTURED, on ? SWITCH_ON : SWITCH_OFF, right, middle - SWITCH_HEIGHT / 2, SWITCH_WIDTH, SWITCH_HEIGHT,
				Palette.alpha(0xFFFFFF, button.active ? 0xFF : 0x60)
			);
			extractName(graphics, button, text.name, icon, right - GAP, middle);
			return;
		}

		Font font = Minecraft.getInstance().font;
		int nameWidth = font.width(withoutDots(text.name)) + (icon == null ? 0 : ICON + 6);
		if (text.value == null && button.getX() + PADDING + nameWidth > right - ARROW_WIDTH - 5) {
			// On the smallest screens, showing the whole name matters more than the arrow.
			extractName(graphics, button, text.name, icon, right + 4, middle);
			return;
		}

		right -= ARROW_WIDTH;
		graphics.blitSprite(
			RenderPipelines.GUI_TEXTURED, button instanceof CycleButton<?> ? CYCLE : OPEN, right, middle - ARROW_HEIGHT / 2, ARROW_WIDTH, ARROW_HEIGHT,
			Palette.alpha(0xFFFFFF, button.active ? 0xFF : 0x60)
		);
		right -= 5;
		if (text.value != null) {
			right = extractValue(graphics, button, text.value, right, middle);
		}

		extractName(graphics, button, text.name, icon, right, middle);
	}

	/** Draws the name and value of a slider with a thin track below them. */
	public static void extractSlider(final GuiGraphicsExtractor graphics, final AbstractWidget slider, final double position, final boolean lit) {
		Text text = Text.of(slider.getMessage());
		int middle = slider.getY() + slider.getHeight() / 2 - 3;
		int right = slider.getRight() - PADDING;
		if (text.value != null) {
			right = extractValue(graphics, slider, text.value, right, middle);
		}

		extractName(graphics, slider, text.name, null, right, middle);
		// The game maps the pointer to the full width less half a handle at each end, and so does this track.
		int left = slider.getX() + 4;
		int end = slider.getRight() - 4;
		int trackY = slider.getBottom() - 5;
		int handle = left + (int)Math.round(Mth.clamp(position, 0.0, 1.0) * (end - left));
		graphics.fill(left, trackY, end, trackY + 2, Palette.OUTLINE);
		graphics.fill(left, trackY, handle, trackY + 2, slider.active ? Palette.ACCENT : Palette.FAINT);
		int knobX = Mth.clamp(handle - KNOB_WIDTH / 2, slider.getX() + 2, slider.getRight() - 2 - KNOB_WIDTH);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, lit ? KNOB_HIGHLIGHTED : KNOB, knobX, trackY - 3, KNOB_WIDTH, KNOB_HEIGHT);
	}

	/** Draws a right aligned value and returns where the name has to stop. */
	private static int extractValue(final GuiGraphicsExtractor graphics, final AbstractWidget widget, final Component value, final int right, final int middle) {
		Font font = Minecraft.getInstance().font;
		int most = (widget.getWidth() - 2 * PADDING) * 3 / 5;
		Component shown = shorten(font, value, most);
		int left = right - font.width(shown);
		graphics.text(font, shown, left, middle - 4, widget.active ? Palette.ACCENT : Palette.FAINT);
		return left - GAP;
	}

	/** Draws the icon, if there is one, and the name, which is cut short at {@code right}. */
	private static void extractName(
		final GuiGraphicsExtractor graphics, final AbstractWidget widget, final Component name, final @Nullable Identifier icon, final int right, final int middle
	) {
		Font font = Minecraft.getInstance().font;
		int left = widget.getX() + PADDING;
		if (icon != null) {
			graphics.blitSprite(
				RenderPipelines.GUI_TEXTURED, icon, left, middle - ICON / 2, ICON, ICON, Palette.alpha(0xFFFFFF, widget.active ? 0xFF : 0x60)
			);
			left += ICON + 6;
		}

		graphics.text(font, shorten(font, withoutDots(name), right - left), left, middle - 4, widget.active ? Palette.LIGHT : Palette.FAINT);
	}

	/** "Controls..." opens another screen, which the arrow beside it already says. */
	public static Component withoutDots(final Component name) {
		String text = name.getString();
		String shorter = text.endsWith("...") ? text.substring(0, text.length() - 3) : text.endsWith("\u2026") ? text.substring(0, text.length() - 1) : text;
		return shorter.length() == text.length() ? name : Component.literal(shorter.stripTrailing()).withStyle(name.getStyle());
	}

	/** Ends text that is too long with an ellipsis. */
	public static Component shorten(final Font font, final Component text, final int room) {
		if (font.width(text) <= room) {
			return text;
		}

		return Component.literal(font.plainSubstrByWidth(text.getString(), Math.max(room - font.width("..."), 0)).stripTrailing() + "...").withStyle(text.getStyle());
	}
}
