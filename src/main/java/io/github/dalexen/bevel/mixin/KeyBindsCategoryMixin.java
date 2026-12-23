package io.github.dalexen.bevel.mixin;

import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Lines key bind categories up with the names of the keys below them. */
@Mixin(targets = "net.minecraft.client.gui.screens.options.controls.KeyBindsList$CategoryEntry")
abstract class KeyBindsCategoryMixin {
	/** Replaces an x that was worked out from the width of the screen with one from the row itself. */
	@ModifyArg(method = "extractContent", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/FocusableTextWidget;setPosition(II)V"), index = 0)
	private int bevel$moveIntoRow(final int x) {
		return ((AbstractSelectionList.Entry<?>)(Object)this).getContentX();
	}
}
