package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.Palette;
import io.github.dalexen.bevel.Recolour;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
abstract class LoadingOverlayMixin {
	@Shadow
	private float currentProgress;

	@Redirect(method = "extractRenderState", at = @At(value = "INVOKE", target = "Ljava/util/function/IntSupplier;getAsInt()I"))
	private int bevel$background(final IntSupplier brandBackground) {
		return Palette.INK;
	}

	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void bevel$forgetPanels(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		Recolour.forgetPanels();
	}

	@Inject(method = "extractProgressBar", at = @At("HEAD"), cancellable = true)
	private void bevel$progressBar(
		final GuiGraphicsExtractor graphics, final int x0, final int y0, final int x1, final int y1, final float fade, final CallbackInfo ci
	) {
		int alpha = Math.round(fade * 255.0F);
		int top = (y0 + y1) / 2 - 2;
		int filled = Mth.ceil((x1 - x0) * this.currentProgress);
		graphics.fill(x0, top, x1, top + 4, Palette.alpha(Palette.PANEL, alpha));
		graphics.fill(x0, top, x0 + filled, top + 4, Palette.alpha(Palette.ACCENT, alpha));
		graphics.fill(x0, top + 3, x0 + filled, top + 4, Palette.alpha(Palette.ACCENT_DARK, alpha));
		ci.cancel();
	}
}
