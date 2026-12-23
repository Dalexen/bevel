package io.github.dalexen.bevel.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.dalexen.bevel.DockedRecipeBook;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookTabButton;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stands the recipe book on the hotbar next to the panel, with its tabs on top. */
@Mixin(RecipeBookComponent.class)
abstract class RecipeBookComponentMixin implements DockedRecipeBook {
	/** The width of the panels that have a recipe book. */
	@Unique
	private static final int BEVEL$PANEL_WIDTH = 176;

	@Unique
	private boolean bevel$docked;
	@Unique
	private int bevel$hotbarTop;
	@Unique
	private float bevel$openness;
	@Unique
	private int bevel$panelLeft;

	@Shadow
	private int width;
	@Shadow
	private boolean widthTooNarrow;
	@Shadow
	private @Nullable EditBox searchBox;
	@Shadow
	@Final
	private List<RecipeBookTabButton> tabButtons;

	@Shadow
	public abstract boolean isVisible();

	@Shadow
	private int getXOrigin() {
		throw new AssertionError();
	}

	@Shadow
	private int getYOrigin() {
		throw new AssertionError();
	}

	@Override
	public void bevel$dock(final boolean docked, final int hotbarTop) {
		this.bevel$docked = docked;
		this.bevel$hotbarTop = hotbarTop;
	}

	@Override
	public void bevel$setOpenness(final float openness, final int panelLeft) {
		this.bevel$openness = openness;
		this.bevel$panelLeft = panelLeft;
	}

	/** Where the panel goes: beside the book, or in the middle without one. */
	@ModifyReturnValue(method = "updateScreenPosition", at = @At("RETURN"))
	private int bevel$placePanel(final int left, final int width, final int imageWidth) {
		if (!this.bevel$docked) {
			return left;
		}

		return this.isVisible() && !this.widthTooNarrow ? DockedRecipeBook.panelLeft(width, imageWidth) : (width - imageWidth) / 2;
	}

	/** The left of the book. Everything in it is placed by this. */
	@ModifyReturnValue(method = "getXOrigin", at = @At("RETURN"))
	private int bevel$placeX(final int x) {
		return this.bevel$docked && !this.widthTooNarrow ? DockedRecipeBook.panelLeft(this.width, BEVEL$PANEL_WIDTH) - WIDTH - GAP : x;
	}

	/** The top of the book. Everything in it is placed by this. */
	@ModifyReturnValue(method = "getYOrigin", at = @At("RETURN"))
	private int bevel$placeY(final int y) {
		return this.bevel$docked ? this.bevel$hotbarTop - 1 - HEIGHT : y;
	}

	/** Lines the tabs up on top of the book. The game has them on its left side. */
	@Inject(method = "updateTabs", at = @At("TAIL"))
	private void bevel$placeTabs(final boolean isFiltering, final CallbackInfo ci) {
		if (this.bevel$docked) {
			int x = this.getXOrigin() + 4;
			for (RecipeBookTabButton tab : this.tabButtons) {
				if (tab.visible) {
					tab.setRectangle(TAB_WIDTH, TAB_HEIGHT, x, this.getYOrigin() - TAB_HEIGHT);
					x += TAB_WIDTH + 2;
				}
			}
		}
	}

	/** Clicks on the book and its tabs must not throw the carried item. */
	@ModifyReturnValue(method = "hasClickedOutside", at = @At("RETURN"))
	private boolean bevel$bookIsInside(
		final boolean outside, final double x, final double y, final int leftPos, final int topPos, final int imageWidth, final int imageHeight
	) {
		if (!this.bevel$docked || !this.isVisible()) {
			return outside;
		}

		boolean onPanel = x >= leftPos && y >= topPos && x < leftPos + imageWidth && y < topPos + imageHeight;
		double bookX = x - this.getXOrigin();
		double bookY = y - this.getYOrigin();
		return !onPanel && (bookX < 0 || bookX >= WIDTH || bookY < -TAB_HEIGHT || bookY >= HEIGHT);
	}

	/** The book is still drawn while it slides back in. */
	@ModifyExpressionValue(
		method = "extractRenderState",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/recipebook/RecipeBookComponent;isVisible()Z")
	)
	private boolean bevel$drawWhileClosing(final boolean visible) {
		return visible || this.bevel$docked && this.bevel$openness > 0.0F && this.searchBox != null;
	}

	/** Until the book is all the way out, its recipes are not where they look. */
	@Unique
	private boolean bevel$moving() {
		return this.bevel$docked && this.bevel$openness < 1.0F;
	}

	/** Hides tooltips until the recipes have stopped moving. */
	@Inject(method = "extractTooltip", at = @At("HEAD"), cancellable = true)
	private void bevel$noTooltipWhileMoving(
		final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final @Nullable Slot hoveredSlot, final CallbackInfo ci
	) {
		if (this.bevel$moving()) {
			ci.cancel();
		}
	}

	/** Ignores clicks until the recipes have stopped moving. */
	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void bevel$noClicksWhileMoving(final MouseButtonEvent event, final boolean doubleClick, final CallbackInfoReturnable<Boolean> cir) {
		if (this.bevel$moving()) {
			cir.setReturnValue(false);
		}
	}

	/** Moves the book to where it is right now and cuts off the part that is still behind the panel. */
	@Inject(method = "extractRenderState", at = @At("HEAD"))
	private void bevel$startSlide(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		if (this.bevel$docked) {
			float hidden = 1.0F - this.bevel$openness;
			graphics.pose().pushMatrix();
			if (this.widthTooNarrow) {
				graphics.enableScissor(0, -RISE, graphics.guiWidth(), this.bevel$hotbarTop);
				graphics.pose().translate(0.0F, Math.round(RISE * hidden));
			} else {
				// The screen has already moved everything with the panel. The book comes out from behind its left edge.
				graphics.enableScissor(-graphics.guiWidth(), -RISE, this.bevel$panelLeft - GAP, graphics.guiHeight() + RISE);
				int resting = this.bevel$panelLeft - WIDTH - GAP;
				graphics.pose().translate(resting - this.getXOrigin() + Math.round(WIDTH * hidden), 0.0F);
			}
		}
	}

	/** Ends what {@link #bevel$startSlide} started. */
	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void bevel$endSlide(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		if (this.bevel$docked) {
			graphics.disableScissor();
			graphics.pose().popMatrix();
		}
	}
}
