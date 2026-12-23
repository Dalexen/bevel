package io.github.dalexen.bevel.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Centres the inventory label over the inventory. The other two labels already are. */
@Mixin(MerchantScreen.class)
abstract class MerchantScreenMixin extends AbstractContainerScreen<MerchantMenu> {
	private MerchantScreenMixin(final MerchantMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title);
	}

	/** Moves the label from the left of the inventory to its middle. */
	@ModifyArg(
		method = "extractLabels",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V", ordinal = 2),
		index = 2
	)
	private int bevel$centreInventoryTitle(final int x) {
		return x + 81 - this.font.width(this.playerInventoryTitle) / 2;
	}
}
