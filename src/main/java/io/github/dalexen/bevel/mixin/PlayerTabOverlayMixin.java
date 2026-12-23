package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.Palette;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(PlayerTabOverlay.class)
abstract class PlayerTabOverlayMixin {
	@ModifyConstant(method = "extractRenderState", constant = @Constant(intValue = Integer.MIN_VALUE))
	private int bevel$panel(final int color) {
		return Palette.alpha(Palette.INK, 0xD0);
	}
}
