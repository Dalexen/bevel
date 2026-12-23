package io.github.dalexen.bevel.mixin;

import net.minecraft.client.gui.Hud;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Glides the hotbar selector to the chosen slot. */
@Mixin(Hud.class)
abstract class HudMixin {
	@Unique
	private float bevel$selectorX = Float.NaN;
	@Unique
	private long bevel$lastFrame;

	@ModifyArg(
		method = "extractItemHotbar",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
			ordinal = 1
		),
		index = 2
	)
	private int bevel$glideSelector(final int target) {
		long now = Util.getMillis();
		long elapsed = now - this.bevel$lastFrame;
		this.bevel$lastFrame = now;
		// A long gap or jump means the hotbar was hidden or the window was resized, not that a slot was picked.
		if (Float.isNaN(this.bevel$selectorX) || elapsed > 250L || Math.abs(target - this.bevel$selectorX) > 180.0F) {
			this.bevel$selectorX = target;
		} else {
			this.bevel$selectorX = Mth.lerp(1.0F - (float)Math.exp(-elapsed / 35.0F), this.bevel$selectorX, target);
		}

		return Math.round(this.bevel$selectorX);
	}
}
