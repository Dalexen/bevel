package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.ContainerSlide;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Glides the hotbar selector to the chosen slot, and shares the hotbar with open containers. */
@Mixin(Hud.class)
abstract class HudMixin {
	@Unique
	private float bevel$selectorX = Float.NaN;
	@Unique
	private long bevel$lastFrame;

	/**
	 * Moves the selector part of the way each frame. The time since the last frame decides how far, so the speed is
	 * the same at any frame rate.
	 */
	@ModifyArg(
		method = "extractItemHotbar",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
			ordinal = 1
		),
		index = 2
	)
	private int bevel$glideSelector(final int target) {
		long now = Util.getMillis();
		long elapsed = now - this.bevel$lastFrame;
		this.bevel$lastFrame = now;
		// A long gap or jump means the hotbar was hidden or the window was resized, not that a slot was picked.
		if (Float.isNaN(this.bevel$selectorX) || elapsed > 250L || Math.abs(target - this.bevel$selectorX) > 180.0F) {
			this.bevel$selectorX = target;
		} else {
			this.bevel$selectorX = Mth.lerp(1.0F - (float)Math.exp(-elapsed / 35.0F), this.bevel$selectorX, target);
		}

		return Math.round(this.bevel$selectorX);
	}

	/** Leaves the hotbar out of the HUD while an open container draws it. */
	@Inject(method = "extractHotbarAndDecorations", at = @At("HEAD"), cancellable = true)
	private void bevel$leaveHotbarToContainer(final GuiGraphicsExtractor graphics, final DeltaTracker deltaTracker, final CallbackInfo ci) {
		if (ContainerSlide.hidesHudHotbar()) {
			ci.cancel();
		}
	}

	/** Everything after the hotbar itself rides on top of the open container. */
	@Inject(
		method = "extractHotbarAndDecorations",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;canHurtPlayer()Z")
	)
	private void bevel$liftBars(final GuiGraphicsExtractor graphics, final DeltaTracker deltaTracker, final CallbackInfo ci) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(ContainerSlide.barsX(), -ContainerSlide.barsLift());
	}

	/** Ends what {@link #bevel$liftBars} started. */
	@Inject(method = "extractHotbarAndDecorations", at = @At("TAIL"))
	private void bevel$dropBars(final GuiGraphicsExtractor graphics, final DeltaTracker deltaTracker, final CallbackInfo ci) {
		graphics.pose().popMatrix();
	}

	/** The name of the held item would be in front of the panel. */
	@Inject(method = "extractSelectedItemName", at = @At("HEAD"), cancellable = true)
	private void bevel$hideItemName(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
		if (ContainerSlide.drawingHud()) {
			ci.cancel();
		}
	}

	/** The container draws the items in the hotbar, so that dragging and pointing at them works. The off hand stays. */
	@Inject(method = "extractSlot", at = @At("HEAD"), cancellable = true)
	private void bevel$leaveItemsToContainer(
		final GuiGraphicsExtractor graphics,
		final int x,
		final int y,
		final DeltaTracker deltaTracker,
		final Player player,
		final ItemStack itemStack,
		final int seed,
		final CallbackInfo ci
	) {
		if (ContainerSlide.drawingHud() && Math.abs(x + 8 - graphics.guiWidth() / 2) < ContainerSlide.HOTBAR_WIDTH / 2) {
			ci.cancel();
		}
	}
}
