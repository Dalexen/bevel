package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.Palette;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fills the track up to the handle. */
@Mixin(AbstractSliderButton.class)
abstract class AbstractSliderButtonMixin extends AbstractWidget {
	@Shadow
	protected double value;

	private AbstractSliderButtonMixin(final int x, final int y, final int width, final int height, final Component message) {
		super(x, y, width, height, message);
	}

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
		if (this.active && handle > this.getX() + 2) {
			int strength = (int)(this.alpha * 0xA0);
			graphics.fill(this.getX() + 2, this.getY() + 2, handle + 2, this.getBottom() - 2, Palette.alpha(Palette.ACCENT_DARK, strength));
			graphics.fill(this.getX() + 2, this.getBottom() - 3, handle + 2, this.getBottom() - 2, Palette.alpha(Palette.ACCENT, strength));
		}
	}
}
