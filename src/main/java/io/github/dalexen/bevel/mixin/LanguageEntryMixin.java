package io.github.dalexen.bevel.mixin;

import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Centres languages in their row. The game centres them on a list that is as wide as the screen. */
@Mixin(targets = "net.minecraft.client.gui.screens.options.LanguageSelectScreen$LanguageSelectionList$Entry")
abstract class LanguageEntryMixin {
	/** Replaces an x that was worked out from the width of the screen with one from the row itself. */
	@ModifyArg(method = "extractContent", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;centeredText(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"), index = 2)
	private int bevel$moveIntoRow(final int x) {
		return ((AbstractSelectionList.Entry<?>)(Object)this).getContentXMiddle();
	}
}
