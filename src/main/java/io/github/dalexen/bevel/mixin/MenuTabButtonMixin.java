package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.Palette;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(MenuTabBar.MenuTabButton.class)
abstract class MenuTabButtonMixin {
	@ModifyConstant(method = "extractWidgetRenderState", constant = @Constant(intValue = -1))
	private int bevel$underline(final int color) {
		return Palette.ACCENT;
	}
}
