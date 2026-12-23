package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.Palette;
import io.github.dalexen.bevel.Recolour;
import io.github.dalexen.bevel.SettingRow;
import io.github.dalexen.bevel.SettingStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fills the track up to the handle, and draws the sliders on settings screens as rows. */
@Mixin(AbstractSliderButton.class)
abstract class AbstractSliderButtonMixin extends AbstractWidget {
	@Shadow
	protected double value;
	@Shadow
	protected boolean canChangeValue;

	private AbstractSliderButtonMixin(final int x, final int y, final int width, final int height, final Component message) {
		super(x, y, width, height, message);
	}

	/** On a settings screen, draws the slider as a row with its name, value and a thin track. */
	@Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
	private void bevel$extractRow(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		if (SettingStyle.of(this) == SettingStyle.NORMAL || !Recolour.hasOwnWidgets()) {
			return;
		}

		ci.cancel();
		boolean lit = this.isActive() && (this.isHovered() || this.isFocused());
		Identifier background = !this.active ? SettingRow.BACKGROUND_DISABLED : lit ? SettingRow.BACKGROUND_HIGHLIGHTED : SettingRow.BACKGROUND;
		graphics.blitSprite(
			RenderPipelines.GUI_TEXTURED, background, this.getX(), this.getY(), this.getWidth(), this.getHeight(), ARGB.white(this.alpha)
		);
		SettingRow.extractSlider(graphics, this, this.value, this.isActive() && (this.isHovered() || this.canChangeValue));
		this.handleCursor(graphics);
	}

	/** Everywhere else, colours the part of the track that the handle has passed. */
	@Inject(
		method = "extractWidgetRenderState",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V",
			ordinal = 0,
			shift = At.Shift.AFTER
		)
	)
	private void bevel$fillTrack(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		int handle = this.getX() + (int)(this.value * (this.width - 8));
		// A resource pack's own slider is left as it was drawn.
		if (this.active && Recolour.hasOwnWidgets() && handle > this.getX() + 2) {
			int strength = (int)(this.alpha * 0xA0);
			graphics.fill(this.getX() + 2, this.getY() + 2, handle + 2, this.getBottom() - 2, Palette.alpha(Palette.ACCENT_DARK, strength));
			graphics.fill(this.getX() + 2, this.getBottom() - 3, handle + 2, this.getBottom() - 2, Palette.alpha(Palette.ACCENT, strength));
		}
	}
}
