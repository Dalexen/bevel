package io.github.dalexen.bevel.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import io.github.dalexen.bevel.Recolour;
import io.github.dalexen.bevel.SettingRow;
import io.github.dalexen.bevel.SettingStyle;
import io.github.dalexen.bevel.SettingsRail;
import net.minecraft.client.gui.ActiveTextCollector;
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
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fades between the normal and highlighted button instead of switching at once, and draws settings as rows and tiles. */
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

	/** Draws the plain button, and the highlighted one over it at an opacity that follows the pointer. */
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
		boolean lit = sprite.equals(SPRITES.get(true, true));
		boolean row = this.bevel$isRow();
		Identifier normal = row ? SettingRow.BACKGROUND : SPRITES.get(true, false);
		Identifier highlighted = row ? SettingRow.BACKGROUND_HIGHLIGHTED : SPRITES.get(true, true);
		Identifier disabled = row ? SettingRow.BACKGROUND_DISABLED : SPRITES.get(false, false);
		long now = Util.getMillis();
		float step = Math.min(now - this.bevel$lastFrame, 50L) / FADE_MILLIS;
		this.bevel$lastFrame = now;
		this.bevel$glow = this.active ? Mth.clamp(this.bevel$glow + (lit ? step : -step), 0.0F, 1.0F) : 0.0F;
		original.call(graphics, pipeline, this.active ? normal : disabled, x, y, width, height, color);
		if (this.bevel$glow > 0.0F) {
			original.call(graphics, pipeline, highlighted, x, y, width, height, ARGB.white(this.alpha * this.bevel$glow));
		}

		if (row) {
			SettingRow.extractButton(graphics, this, SettingStyle.of(this) == SettingStyle.TILE ? SettingsRail.icon(this.getMessage()) : null);
		}
	}

	/** The name and value were drawn along with the background. */
	@Inject(method = "extractDefaultLabel", at = @At("HEAD"), cancellable = true)
	private void bevel$skipLabel(final ActiveTextCollector output, final CallbackInfo ci) {
		if (this.bevel$isRow()) {
			ci.cancel();
		}
	}

	/** A resource pack with buttons of its own keeps them in the settings too. */
	@Unique
	private boolean bevel$isRow() {
		return SettingStyle.of(this) != SettingStyle.NORMAL && Recolour.hasOwnWidgets();
	}
}
