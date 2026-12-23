package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.ContainerSlide;
import io.github.dalexen.bevel.Recolour;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GuiGraphicsExtractor.class)
abstract class GuiGraphicsExtractorMixin {
	@ModifyVariable(
		method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",
		at = @At("HEAD"),
		argsOnly = true,
		ordinal = 2
	)
	private int bevel$lightenPanelLabels(final int color) {
		return Recolour.label(color);
	}

	/** The player, enchanting book, armour stand and banner previews ignore the pose, so they are moved by hand. */
	@ModifyVariable(method = {"entity", "book", "bannerPattern"}, at = @At("HEAD"), argsOnly = true, name = "y0")
	private int bevel$slidePreviewTop(final int y0) {
		return y0 + ContainerSlide.current();
	}

	@ModifyVariable(method = {"entity", "book", "bannerPattern"}, at = @At("HEAD"), argsOnly = true, name = "y1")
	private int bevel$slidePreviewBottom(final int y1) {
		return y1 + ContainerSlide.current();
	}
}
