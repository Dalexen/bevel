package io.github.dalexen.bevel.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.dalexen.bevel.ContainerSlide;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Moves the active effects clear of the widened panel, and of the tab on the right of the creative inventory. */
@Mixin(EffectsInInventory.class)
abstract class EffectsInInventoryMixin {
	@Shadow
	@Final
	private AbstractContainerScreen<?> screen;

	/** Adds whatever sticks out on the right to the width that the effects are placed by. */
	@ModifyExpressionValue(
		method = "extractRenderState",
		at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;imageWidth:I", opcode = Opcodes.GETFIELD)
	)
	private int bevel$clearSideTab(final int width) {
		ContainerSlide.Sliding container = (ContainerSlide.Sliding)this.screen;
		return this.screen instanceof CreativeModeInventoryScreen && container.bevel$merged() ? width + 26 : width + container.bevel$margin();
	}
}
