package io.github.dalexen.bevel.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps the rows of key binds inside the space beside the settings rail. */
@Mixin(KeyBindsList.class)
abstract class KeyBindsListMixin {
	/** Leaves room for the scroll bar next to the rows. */
	@ModifyReturnValue(method = "getRowWidth", at = @At("RETURN"))
	private int bevel$fitRows(final int width) {
		return Math.min(width, ((AbstractSelectionList<?>)(Object)this).getWidth() - 28);
	}
}
