package io.github.dalexen.bevel;

import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** One category in the {@link SettingsRail}. Shows only its icon when the rail is too narrow for the name. */
public class SettingsTab extends AbstractButton {
	private static final int ICON = 12;
	private static final int LABEL_X = 25;
	private final Identifier icon;
	private final boolean current;
	private final Consumer<InputWithModifiers> onPress;
	/** The width that the tooltip was last chosen for. */
	private int tooltipWidth = -1;

	/** Makes a tab. The {@link SettingsRail} gives it its place and size before every frame. */
	public SettingsTab(final Component name, final Identifier icon, final boolean current, final Consumer<InputWithModifiers> onPress) {
		super(0, 0, 0, 0, SettingRow.withoutDots(name));
		this.icon = icon;
		this.current = current;
		this.onPress = onPress;
	}

	/** Whether this is the category that is open. */
	public boolean isCurrent() {
		return this.current;
	}

	@Override
	public void onPress(final InputWithModifiers input) {
		this.onPress.accept(input);
	}

	@Override
	protected void extractContents(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		Font font = Minecraft.getInstance().font;
		int left = this.getX();
		int right = this.getRight() - 1;
		if (this.current) {
			graphics.fill(left, this.getY(), right, this.getBottom(), Palette.PANEL);
			graphics.fill(left, this.getY(), left + 2, this.getBottom(), Palette.ACCENT);
		} else if (this.active && this.isHoveredOrFocused()) {
			graphics.fill(left, this.getY(), right, this.getBottom(), Palette.alpha(Palette.EDGE, 0x50));
		}

		int middle = this.getY() + this.getHeight() / 2;
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, this.icon, left + 7, middle - ICON / 2, ICON, ICON, Palette.alpha(0xFFFFFF, this.active ? 0xFF : 0x60));
		int room = right - 3 - (left + LABEL_X);
		boolean cut = font.width(this.getMessage()) > room;
		if (room > 0) {
			int color = !this.active ? Palette.FAINT : this.current || this.isHoveredOrFocused() ? Palette.LIGHT : Palette.MUTED;
			graphics.text(font, SettingRow.shorten(font, this.getMessage(), room), left + LABEL_X, middle - 4, color);
		}

		if (this.tooltipWidth != this.getWidth()) {
			this.tooltipWidth = this.getWidth();
			this.setTooltip(cut ? Tooltip.create(this.getMessage()) : null);
		}
	}

	@Override
	protected void updateWidgetNarration(final NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
