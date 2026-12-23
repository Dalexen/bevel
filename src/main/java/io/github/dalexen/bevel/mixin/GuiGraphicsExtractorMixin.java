package io.github.dalexen.bevel.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.github.dalexen.bevel.ContainerSlide;
import io.github.dalexen.bevel.Recolour;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Catches the few things that containers draw in ways that cannot be changed from the container itself. */
@Mixin(GuiGraphicsExtractor.class)
abstract class GuiGraphicsExtractorMixin {
	/** Every label ends up here, so dark ones meant for a light panel are lightened here. */
	@ModifyVariable(
		method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",
		at = @At("HEAD"),
		argsOnly = true,
		ordinal = 2
	)
	private int bevel$lightenPanelLabels(final int color) {
		return Recolour.label(color);
	}

	/** Every container draws its panel with this method. See {@link ContainerSlide#onPanelDrawn}. */
	@Inject(
		method = "blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V",
		at = @At("RETURN")
	)
	private void bevel$widenPanel(
		final RenderPipeline pipeline, final Identifier texture, final int x, final int y, final float u, final float v,
		final int width, final int height, final int textureWidth, final int textureHeight, final CallbackInfo ci
	) {
		ContainerSlide.onPanelDrawn((GuiGraphicsExtractor)(Object)this, texture, x, y, u, v, width, height, textureWidth, textureHeight);
	}

	/** The player, enchanting book, armour stand and banner previews ignore the pose, so they are moved by hand. */
	@ModifyVariable(method = {"entity", "book", "bannerPattern"}, at = @At("HEAD"), argsOnly = true, name = "y0")
	private int bevel$slidePreviewTop(final int y0) {
		return y0 + ContainerSlide.currentY();
	}

	/** See {@link #bevel$slidePreviewTop}. */
	@ModifyVariable(method = {"entity", "book", "bannerPattern"}, at = @At("HEAD"), argsOnly = true, name = "y1")
	private int bevel$slidePreviewBottom(final int y1) {
		return y1 + ContainerSlide.currentY();
	}

	/** See {@link #bevel$slidePreviewTop}. */
	@ModifyVariable(method = {"entity", "book", "bannerPattern"}, at = @At("HEAD"), argsOnly = true, name = "x0")
	private int bevel$slidePreviewLeft(final int x0) {
		return x0 + ContainerSlide.currentX();
	}

	/** See {@link #bevel$slidePreviewTop}. */
	@ModifyVariable(method = {"entity", "book", "bannerPattern"}, at = @At("HEAD"), argsOnly = true, name = "x1")
	private int bevel$slidePreviewRight(final int x1) {
		return x1 + ContainerSlide.currentX();
	}
}
