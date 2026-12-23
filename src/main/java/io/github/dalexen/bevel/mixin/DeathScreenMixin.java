package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.Bevel;
import io.github.dalexen.bevel.Palette;
import java.util.List;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A band across the screen with a heart that breaks, a large title and the buttons side by side below it. */
@Mixin(DeathScreen.class)
abstract class DeathScreenMixin extends Screen {
	@Unique
	private static final Identifier BEVEL$HEART_LEFT = Identifier.fromNamespaceAndPath(Bevel.ID, "death/heart_left");
	@Unique
	private static final Identifier BEVEL$HEART_RIGHT = Identifier.fromNamespaceAndPath(Bevel.ID, "death/heart_right");
	@Unique
	private static final int BEVEL$HEART_WIDTH = 39;
	@Unique
	private static final int BEVEL$HEART_HEIGHT = 33;
	@Unique
	private static final int BEVEL$BAND_HEIGHT = 130;
	@Unique
	private static final int BEVEL$BUTTON_WIDTH = 150;
	/** The band, a gap and the buttons. */
	@Unique
	private static final int BEVEL$HEIGHT = BEVEL$BAND_HEIGHT + 34;
	/** The buttons cannot be pressed for this many ticks. */
	@Unique
	private static final int BEVEL$DELAY = 20;

	@Unique
	private final long bevel$openedAt = Util.getMillis();

	@Shadow
	private int delayTicker;
	@Shadow
	@Final
	private @Nullable Component causeOfDeath;
	@Shadow
	@Final
	private Component deathScore;
	@Shadow
	@Final
	private List<Button> exitButtons;

	private DeathScreenMixin(final Component title) {
		super(title);
	}

	/** The top of the band. Together with the buttons it is in the middle of the screen. */
	@Unique
	private int bevel$top() {
		return (this.height - BEVEL$HEIGHT) / 2;
	}

	/** Runs from 0 to 1, slowing down towards the end. */
	@Unique
	private float bevel$progress(final int delay, final int millis) {
		float left = 1.0F - Mth.clamp((Util.getMillis() - this.bevel$openedAt - delay) / (float)millis, 0.0F, 1.0F);
		return 1.0F - left * left * left;
	}

	/** Puts the buttons side by side below the band. */
	@Inject(method = "init", at = @At("TAIL"))
	private void bevel$placeButtons(final CallbackInfo ci) {
		int x = this.width / 2 - BEVEL$BUTTON_WIDTH - 4;
		for (Button button : this.exitButtons) {
			button.setRectangle(BEVEL$BUTTON_WIDTH, 20, x, this.bevel$top() + BEVEL$BAND_HEIGHT + 14);
			x += BEVEL$BUTTON_WIDTH + 8;
		}
	}

	/** The colour at the top of the screen. */
	@ModifyConstant(method = "extractDeathBackground", constant = @Constant(intValue = 1615855616))
	private static int bevel$topShade(final int color) {
		return 0x7030080F;
	}

	/** The colour at the bottom of the screen. */
	@ModifyConstant(method = "extractDeathBackground", constant = @Constant(intValue = -1602211792))
	private static int bevel$bottomShade(final int color) {
		return 0xD0160509;
	}

	/** Draws the band as it opens from the middle, and the heart as it breaks. */
	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void bevel$extractBand(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		int middle = this.width / 2;
		int top = this.bevel$top();
		int bottom = top + BEVEL$BAND_HEIGHT;
		int reach = Math.round((middle + 1) * this.bevel$progress(0, 450));
		graphics.fill(middle - reach, top, middle + reach, bottom, Palette.alpha(Palette.OUTLINE, 0xB8));
		for (int y : new int[] {top, bottom - 2}) {
			graphics.fill(middle - reach, y, middle + reach, y + 2, Palette.DANGER);
			graphics.fill(middle - reach, y + 1, middle + reach, y + 2, Palette.DANGER_DARK);
		}

		int gap = Math.round(3.0F * this.bevel$progress(350, 300));
		int x = middle - BEVEL$HEART_WIDTH / 2;
		int y = top + 12;
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BEVEL$HEART_LEFT, x - gap, y, BEVEL$HEART_WIDTH, BEVEL$HEART_HEIGHT);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BEVEL$HEART_RIGHT, x + gap, y + gap / 2, BEVEL$HEART_WIDTH, BEVEL$HEART_HEIGHT);
	}

	/** The game also uses this to find links under the pointer, so text must be placed the same way each time. */
	@Inject(method = "visitText", at = @At("HEAD"), cancellable = true)
	private void bevel$placeText(final ActiveTextCollector output, final CallbackInfo ci) {
		ci.cancel();
		ActiveTextCollector.Parameters parameters = output.defaultParameters();
		int middle = this.width / 2;
		int top = this.bevel$top() + 12 + BEVEL$HEART_HEIGHT + 7;
		int scale = Mth.clamp((this.width - 20) / Math.max(this.font.width(this.title), 1), 1, 4);
		output.defaultParameters(this.bevel$fade(parameters, 120).withScale(scale));
		int titleTop = (top + (36 - 9 * scale) / 2) / scale;
		output.accept(TextAlignment.CENTER, middle / scale, titleTop, this.title.copy().withColor(Palette.DANGER));
		if (this.causeOfDeath != null) {
			output.defaultParameters(this.bevel$fade(parameters, 260));
			output.accept(TextAlignment.CENTER, middle, top + 42, this.causeOfDeath);
		}

		output.defaultParameters(this.bevel$fade(parameters, 360));
		output.accept(TextAlignment.CENTER, middle, top + 56, this.deathScore);
		output.defaultParameters(parameters);
	}

	/** Fades a line of text in after a delay. */
	@Unique
	private ActiveTextCollector.Parameters bevel$fade(final ActiveTextCollector.Parameters parameters, final int delay) {
		return new ActiveTextCollector.Parameters(parameters.pose(), Math.max(this.bevel$progress(delay, 400), 0.05F), parameters.scissor());
	}

	/** Shows how long until the buttons can be pressed. */
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void bevel$extractDelay(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		if (this.delayTicker < BEVEL$DELAY) {
			int middle = this.width / 2;
			int y = this.bevel$top() + BEVEL$HEIGHT + 5;
			int reach = Math.round((BEVEL$BUTTON_WIDTH + 4) * Math.min((this.delayTicker + a) / BEVEL$DELAY, 1.0F));
			graphics.fill(middle - reach, y, middle + reach, y + 2, Palette.DANGER);
		}
	}
}
