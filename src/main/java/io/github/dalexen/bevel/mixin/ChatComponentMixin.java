package io.github.dalexen.bevel.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.dalexen.bevel.Palette;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Gives the chat the same tinted background as the rest of the HUD. */
@Mixin(ChatComponent.class)
abstract class ChatComponentMixin {
	/** Tints the black behind each line, whichever way the line is drawn. */
	@ModifyExpressionValue(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;black(F)I"))
	private static int bevel$tintBackdrop(final int color) {
		return Palette.tintBlack(color);
	}
}
