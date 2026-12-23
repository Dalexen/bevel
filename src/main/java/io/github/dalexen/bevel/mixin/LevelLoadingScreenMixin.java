package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.Palette;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(LevelLoadingScreen.class)
abstract class LevelLoadingScreenMixin {
	@ModifyConstant(method = "drawProgressBar", constant = @Constant(intValue = -16711936))
	private int bevel$progress(final int color) {
		return Palette.ACCENT;
	}

	@ModifyConstant(method = "drawProgressBar", constant = @Constant(intValue = -16777216))
	private int bevel$track(final int color) {
		return Palette.PANEL;
	}
}
