package io.github.dalexen.bevel.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.dalexen.bevel.Palette;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChatComponent.class)
abstract class ChatComponentMixin {
	@ModifyExpressionValue(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;black(F)I"))
	private static int bevel$tintBackdrop(final int color) {
		return Palette.tintBlack(color);
	}
}
