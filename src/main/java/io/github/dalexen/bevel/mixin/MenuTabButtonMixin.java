package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.Palette;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Colours the line under the open tab on screens such as Create New World. */
@Mixin(MenuTabBar.MenuTabButton.class)
abstract class MenuTabButtonMixin {
	/** Replaces the white of the line. */
	@ModifyConstant(method = "extractWidgetRenderState", constant = @Constant(intValue = -1))
	private int bevel$underline(final int color) {
		return Palette.ACCENT;
	}
}
