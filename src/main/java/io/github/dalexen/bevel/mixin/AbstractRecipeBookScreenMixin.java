package io.github.dalexen.bevel.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import io.github.dalexen.bevel.ContainerSlide;
import io.github.dalexen.bevel.DockedRecipeBook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.RecipeBookMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Slides the recipe book out from behind the panel, once the panel is up. */
@Mixin(AbstractRecipeBookScreen.class)
abstract class AbstractRecipeBookScreenMixin<T extends RecipeBookMenu> extends AbstractContainerScreen<T> implements ContainerSlide.Sliding {
	@Unique
	private static final float BEVEL$BOOK_MILLIS = 220.0F;

	/** Going straight from another container, the book is out from the start. */
	@Unique
	private float bevel$bookProgress = Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?> ? 1.0F : 0.0F;
	@Unique
	private long bevel$bookMovedAt = Util.getMillis();

	@Shadow
	@Final
	private RecipeBookComponent<?> recipeBookComponent;
	@Shadow
	private boolean widthTooNarrow;

	private AbstractRecipeBookScreenMixin(final T menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title);
	}

	/** The book needs less room than usual, because its tabs are on top instead of on the side. */
	@ModifyConstant(method = "init", constant = @Constant(intValue = 379))
	private int bevel$narrowest(final int width) {
		return this.bevel$merged() ? DockedRecipeBook.MIN_SCREEN_WIDTH : width;
	}

	/** Tells the recipe book where the hotbar is before it places itself. */
	@Inject(
		method = "init",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/recipebook/RecipeBookComponent;init(IILnet/minecraft/client/Minecraft;Z)V")
	)
	private void bevel$dockBook(final CallbackInfo ci) {
		((DockedRecipeBook)this.recipeBookComponent).bevel$dock(this.bevel$merged(), ContainerSlide.hotbarTop());
	}

	/** On a narrow screen the game draws the shade and the panel a second time. */
	@WrapWithCondition(
		method = "extractRenderState",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractRecipeBookScreen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"
		)
	)
	private boolean bevel$drawPanelOnce(final AbstractRecipeBookScreen<?> screen, final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		return !this.bevel$merged();
	}

	@Override
	public void bevel$moveBook(final boolean panelIsUp) {
		long now = Util.getMillis();
		float step = (now - this.bevel$bookMovedAt) / BEVEL$BOOK_MILLIS;
		this.bevel$bookMovedAt = now;
		if (this.recipeBookComponent.isVisible()) {
			if (panelIsUp) {
				this.bevel$bookProgress = Math.min(this.bevel$bookProgress + step, 1.0F);
			}
		} else {
			this.bevel$bookProgress = this.widthTooNarrow ? 0.0F : Math.max(this.bevel$bookProgress - step, 0.0F);
		}

		((DockedRecipeBook)this.recipeBookComponent).bevel$setOpenness(this.bevel$openness(), this.leftPos);
	}

	/** How far out the book is, slowing down towards the end. */
	@Unique
	private float bevel$openness() {
		float left = 1.0F - this.bevel$bookProgress;
		return 1.0F - left * left * left;
	}

	/** The panel moves aside only as far as the book needs, in step with it. */
	@Override
	public int bevel$slideX() {
		if (!this.bevel$merged() || this.widthTooNarrow) {
			return 0;
		}

		int middle = (this.width - this.imageWidth) / 2;
		int aside = DockedRecipeBook.panelLeft(this.width, this.imageWidth);
		return Math.round(Mth.lerp(this.bevel$openness(), middle, aside)) - this.leftPos;
	}

	@Override
	public int bevel$panelShift() {
		return this.leftPos - (this.width - this.imageWidth) / 2;
	}

	@Override
	public int bevel$bookLift() {
		return this.widthTooNarrow && this.recipeBookComponent.isVisible() ? Math.round(DockedRecipeBook.RISE * this.bevel$openness()) : 0;
	}
}
