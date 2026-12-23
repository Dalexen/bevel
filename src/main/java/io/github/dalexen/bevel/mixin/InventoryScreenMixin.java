package io.github.dalexen.bevel.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Centres the crafting label over the crafting grid and its result. */
@Mixin(InventoryScreen.class)
abstract class InventoryScreenMixin extends Screen {
	@Unique
	private static final int BEVEL$CRAFTING_MIDDLE = 134;

	private InventoryScreenMixin(final Component title) {
		super(title);
	}

	/** Replaces the x of the word Crafting. */
	@ModifyArg(
		method = "extractLabels",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"),
		index = 2
	)
	private int bevel$centreLabel(final int x) {
		return BEVEL$CRAFTING_MIDDLE - this.font.width(this.title) / 2;
	}
}
