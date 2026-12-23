package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.Palette;
import io.github.dalexen.bevel.Sidebar;
import io.github.dalexen.bevel.SidebarScreen;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Docks the pause menu in the {@link Sidebar} and removes the player reporting button. */
@Mixin(PauseScreen.class)
abstract class PauseScreenMixin extends Screen implements SidebarScreen {
	@Unique
	private static final int HEADER = 22;

	@Shadow
	@Final
	private static Component PLAYER_REPORTING;
	@Shadow
	@Final
	private boolean showPauseMenu;
	@Unique
	private final long bevel$openedAt = Util.getMillis();
	@Unique
	private Sidebar.Layout bevel$layout = new Sidebar.Layout(0, 0, false);

	private PauseScreenMixin(final Component title) {
		super(title);
	}

	@Override
	public void bevel$arrange(final Font font, final List<AbstractWidget> widgets) {
		if (this.showPauseMenu) {
			// Compared as text, because a disabled button returns its label with a different style.
			String reporting = PLAYER_REPORTING.getString();
			widgets.removeIf(widget -> widget.getMessage().getString().equals(reporting));
			this.bevel$layout = Sidebar.arrange(this, font, widgets, HEADER, Sidebar.PADDING);
			for (AbstractWidget widget : widgets) {
				if (widget instanceof StringWidget && widget.getMessage().equals(this.title)) {
					widget.setPosition(Sidebar.PADDING, this.bevel$layout.headerTop());
				}
			}
		}
	}

	/** Keeps the world in view next to the menu, where vanilla blurs all of it. */
	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void bevel$sidebarBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		if (this.showPauseMenu) {
			graphics.fill(0, 0, this.width, this.height, Palette.alpha(Palette.OUTLINE, 0x60));
			this.bevel$pushSlide(graphics);
			Sidebar.extractPanel(graphics, this);
			Sidebar.extractDockLine(graphics, this, this.bevel$layout);
			int ruleY = this.bevel$layout.headerTop() + 12;
			graphics.fill(Sidebar.PADDING, ruleY, Sidebar.PADDING + 24, ruleY + 2, Palette.ACCENT);
			graphics.pose().popMatrix();
			this.minecraft.gui.hud.extractDeferredSubtitles();
			ci.cancel();
		}
	}

	/** The buttons slide in together with the panel. */
	@Inject(method = "extractRenderState", at = @At("HEAD"))
	private void bevel$openSidebar(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		this.bevel$pushSlide(graphics);
	}

	/** Ends what {@link #bevel$openSidebar} started. */
	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void bevel$closeSidebar(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		graphics.pose().popMatrix();
	}

	/** Moves everything drawn next along with the panel. */
	@Unique
	private void bevel$pushSlide(final GuiGraphicsExtractor graphics) {
		graphics.pose().pushMatrix();
		if (this.showPauseMenu) {
			graphics.pose().translate(Sidebar.slide(this, this.bevel$openedAt), 0.0F);
		}
	}
}
