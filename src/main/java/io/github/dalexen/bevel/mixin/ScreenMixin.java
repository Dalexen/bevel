package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.ContainerSlide;
import io.github.dalexen.bevel.Palette;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves containers while they open, and tints the shade behind them. */
@Mixin(Screen.class)
abstract class ScreenMixin {
	@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
	private void bevel$startSlide(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		ContainerSlide.setCurrent(this instanceof ContainerSlide.Sliding sliding ? sliding.bevel$slideOffset() : 0);
		graphics.pose().pushMatrix();
		graphics.pose().translate(0.0F, ContainerSlide.current());
	}

	@Inject(
		method = "extractRenderStateWithTooltipAndSubtitles",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;extractDeferredElements(IIF)V")
	)
	private void bevel$endSlide(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		graphics.pose().popMatrix();
		ContainerSlide.setCurrent(0);
	}

	/** The shade covers the whole screen, so it stays put while the container moves. */
	@Inject(method = "extractBackground", at = @At("HEAD"))
	private void bevel$holdShade(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(0.0F, -ContainerSlide.current());
	}

	@Inject(method = "extractBackground", at = @At("RETURN"))
	private void bevel$releaseShade(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		graphics.pose().popMatrix();
	}

	@ModifyConstant(method = "extractTransparentBackground", constant = @Constant(intValue = -1072689136))
	private int bevel$topShade(final int color) {
		return Palette.alpha(Palette.OUTLINE, 0x78);
	}

	@ModifyConstant(method = "extractTransparentBackground", constant = @Constant(intValue = -804253680))
	private int bevel$bottomShade(final int color) {
		return Palette.alpha(Palette.OUTLINE, 0xC0);
	}
}
