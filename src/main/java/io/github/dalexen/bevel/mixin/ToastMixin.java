package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.Palette;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** These two toasts have dark text, because vanilla draws them on a light background. */
@Mixin({RecipeToast.class, TutorialToast.class})
abstract class ToastMixin {
	/** The first line. */
	@ModifyConstant(method = "*", constant = @Constant(intValue = -11534256))
	private int bevel$title(final int color) {
		return Palette.ACCENT;
	}

	/** The second line. */
	@ModifyConstant(method = "*", constant = @Constant(intValue = -16777216))
	private int bevel$body(final int color) {
		return Palette.LIGHT;
	}
}
