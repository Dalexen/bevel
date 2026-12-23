package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.ContainerSlide;
import io.github.dalexen.bevel.Palette;
import io.github.dalexen.bevel.SettingsRail;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves containers while they open, and tints the shade behind them. */
@Mixin(Screen.class)
abstract class ScreenMixin {
	/** Set while the container is kept from being drawn over the hotbar. */
	@Unique
	private boolean bevel$clipped;

	/** Moves everything the screen draws from here on by how far it still has to go. */
	@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
	private void bevel$startSlide(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		if (this instanceof ContainerSlide.Sliding container) {
			container.bevel$startFrame();
			ContainerSlide.setCurrent(container.bevel$slideX(), container.bevel$slideY());
		} else {
			ContainerSlide.setCurrent(0, 0);
		}

		graphics.pose().pushMatrix();
		graphics.pose().translate(ContainerSlide.currentX(), ContainerSlide.currentY());
	}

	/** The panel has been drawn. Next come the hotbar and the bars, then the contents of the panel. */
	@Inject(
		method = "extractRenderStateWithTooltipAndSubtitles",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V")
	)
	private void bevel$extractHotbar(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		ContainerSlide.setPainting(null);
		this.bevel$unclip(graphics);
		if (this instanceof ContainerSlide.Sliding container && container.bevel$merged()) {
			this.bevel$leavePose(graphics);
			container.bevel$extractFoot(graphics);
			ContainerSlide.extractHud(graphics, container);
			container.bevel$extractHotbarSlots(graphics);
			if (ContainerSlide.currentY() > 0) {
				this.bevel$clip(graphics, ContainerSlide.hotbarTop() - 1);
			}

			graphics.pose().popMatrix();
		}
	}

	/** Tooltips are drawn next, and those follow the pointer rather than the screen. */
	@Inject(
		method = "extractRenderStateWithTooltipAndSubtitles",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;extractDeferredElements(IIF)V")
	)
	private void bevel$endSlide(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		ContainerSlide.setPainting(null);
		this.bevel$unclip(graphics);
		graphics.pose().popMatrix();
		ContainerSlide.setCurrent(0, 0);
	}

	/** The shade covers the whole screen, so it stays put while the container moves. */
	@Inject(method = "extractBackground", at = @At("HEAD"))
	private void bevel$holdShade(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		this.bevel$leavePose(graphics);
	}

	/** Whatever a container draws after the shade is its panel, which ends where the hotbar begins. */
	@Inject(method = "extractBackground", at = @At("RETURN"))
	private void bevel$releaseShade(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		if (this instanceof ContainerSlide.Sliding container && container.bevel$merged()) {
			this.bevel$clip(graphics, ContainerSlide.hotbarTop() - 1);
			ContainerSlide.setPainting(container);
		}

		graphics.pose().popMatrix();
		SettingsRail.extract(graphics, (Screen)(Object)this);
	}

	/** Goes back to where things are at rest, for what does not move with the container. */
	@Unique
	private void bevel$leavePose(final GuiGraphicsExtractor graphics) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(-ContainerSlide.currentX(), -ContainerSlide.currentY());
	}

	/** Cuts off everything drawn below a height, until {@link #bevel$unclip}. */
	@Unique
	private void bevel$clip(final GuiGraphicsExtractor graphics, final int bottom) {
		if (!this.bevel$clipped) {
			graphics.enableScissor(0, 0, graphics.guiWidth(), bottom);
			this.bevel$clipped = true;
		}
	}

	/** Ends the clipping, if there is any. */
	@Unique
	private void bevel$unclip(final GuiGraphicsExtractor graphics) {
		if (this.bevel$clipped) {
			graphics.disableScissor();
			this.bevel$clipped = false;
		}
	}

	/** Containers on the hotbar believe the screen has another size, but the shade still has to cover all of it. */
	@ModifyArg(
		method = "extractTransparentBackground",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fillGradient(IIIIII)V"),
		index = 2
	)
	private int bevel$shadeWidth(final int width) {
		return ContainerSlide.screenWidth();
	}

	/** See {@link #bevel$shadeWidth}. */
	@ModifyArg(
		method = "extractTransparentBackground",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fillGradient(IIIIII)V"),
		index = 3
	)
	private int bevel$shadeHeight(final int height) {
		return ContainerSlide.screenHeight();
	}

	/** The colour at the top of the shade. */
	@ModifyConstant(method = "extractTransparentBackground", constant = @Constant(intValue = -1072689136))
	private int bevel$topShade(final int color) {
		return Palette.alpha(Palette.OUTLINE, 0x78);
	}

	/** The colour at the bottom of the shade. */
	@ModifyConstant(method = "extractTransparentBackground", constant = @Constant(intValue = -804253680))
	private int bevel$bottomShade(final int color) {
		return Palette.alpha(Palette.OUTLINE, 0xC0);
	}
}
