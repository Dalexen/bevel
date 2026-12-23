package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.DockedRecipeBook;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookTabButton;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the tabs of a docked recipe book like those on top of the creative inventory. */
@Mixin(RecipeBookTabButton.class)
abstract class RecipeBookTabButtonMixin extends ImageButton {
	@Unique
	private static final Identifier BEVEL$TAB = Identifier.withDefaultNamespace("container/creative_inventory/tab_top_unselected_2");
	@Unique
	private static final Identifier BEVEL$SELECTED_TAB = Identifier.withDefaultNamespace("container/creative_inventory/tab_top_selected_2");

	@Shadow
	@Final
	private RecipeBookComponent.TabInfo tabInfo;
	@Shadow
	private float animationTime;
	@Shadow
	private boolean selected;

	private RecipeBookTabButtonMixin(final int x, final int y, final int width, final int height, final WidgetSprites sprites, final Button.OnPress onPress) {
		super(x, y, width, height, sprites, onPress);
	}

	/** Only for tabs with the size that a docked book gives them. Others are drawn by the game. */
	@Inject(method = "extractContents", at = @At("HEAD"), cancellable = true)
	private void bevel$extractTopTab(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		if (this.getWidth() != DockedRecipeBook.TAB_WIDTH) {
			return;
		}

		ci.cancel();
		int x = this.getX();
		int y = this.getY();
		int iconY = y + 8;
		if (this.animationTime > 0.0F) {
			// A small hop when there is a new recipe under the tab.
			iconY -= Math.round(3.0F * (float)Math.sin(this.animationTime / 15.0F * Math.PI));
			this.animationTime -= a;
		}

		// The selected tab runs into the book, the others stop at its edge.
		graphics.enableScissor(x, y - 2, x + DockedRecipeBook.TAB_WIDTH, y + DockedRecipeBook.TAB_HEIGHT + (this.selected ? 4 : 0));
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, this.selected ? BEVEL$SELECTED_TAB : BEVEL$TAB, x, y, DockedRecipeBook.TAB_WIDTH, 32);
		graphics.disableScissor();
		if (this.tabInfo.secondaryIcon().isPresent()) {
			graphics.fakeItem(this.tabInfo.primaryIcon(), x + 1, iconY);
			graphics.fakeItem(this.tabInfo.secondaryIcon().get(), x + 9, iconY);
		} else {
			graphics.fakeItem(this.tabInfo.primaryIcon(), x + 5, iconY);
		}
	}
}
