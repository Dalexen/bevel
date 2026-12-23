package io.github.dalexen.bevel.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Fades between the normal and highlighted button instead of switching at once. */
@Mixin(AbstractButton.class)
abstract class AbstractButtonMixin extends AbstractWidget {
	@Unique
	private static final float FADE_MILLIS = 120.0F;

	@Shadow
	@Final
	private static WidgetSprites SPRITES;
	@Unique
	private float bevel$glow;
	@Unique
	private long bevel$lastFrame;

	private AbstractButtonMixin(final int x, final int y, final int width, final int height, final Component message) {
		super(x, y, width, height, message);
	}

	@WrapOperation(
		method = "extractDefaultSprite",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V")
	)
	private void bevel$fadeHighlight(
		final GuiGraphicsExtractor graphics,
		final RenderPipeline pipeline,
		final Identifier sprite,
		final int x,
		final int y,
		final int width,
		final int height,
		final int color,
		final Operation<Void> original
	) {
		Identifier highlighted = SPRITES.get(true, true);
		boolean lit = sprite.equals(highlighted);
		long now = Util.getMillis();
		float step = Math.min(now - this.bevel$lastFrame, 50L) / FADE_MILLIS;
		this.bevel$lastFrame = now;
		this.bevel$glow = this.active ? Mth.clamp(this.bevel$glow + (lit ? step : -step), 0.0F, 1.0F) : 0.0F;
		original.call(graphics, pipeline, lit ? SPRITES.get(true, false) : sprite, x, y, width, height, color);
		if (this.bevel$glow > 0.0F) {
			original.call(graphics, pipeline, highlighted, x, y, width, height, ARGB.white(this.alpha * this.bevel$glow));
		}
	}
}
