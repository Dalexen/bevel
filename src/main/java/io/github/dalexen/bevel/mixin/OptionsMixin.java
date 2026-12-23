package io.github.dalexen.bevel.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.dalexen.bevel.Palette;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Tints the black behind the scoreboard, item names and other HUD text. */
@Mixin(Options.class)
abstract class OptionsMixin {
	/** Both methods return black at the opacity that the player chose. Only the black is changed. */
	@ModifyReturnValue(method = {"getBackgroundColor(F)I", "getBackgroundColor(I)I"}, at = @At("RETURN"))
	private int bevel$tintBackdrop(final int color) {
		return Palette.tintBlack(color);
	}
}
