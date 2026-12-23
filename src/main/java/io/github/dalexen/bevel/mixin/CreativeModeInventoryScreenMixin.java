package io.github.dalexen.bevel.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import io.github.dalexen.bevel.Bevel;
import io.github.dalexen.bevel.ContainerSlide;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The hotbar takes the place of the bottom tabs, so those move to the sides of the panel. */
@Mixin(CreativeModeInventoryScreen.class)
abstract class CreativeModeInventoryScreenMixin
	extends AbstractContainerScreen<CreativeModeInventoryScreen.ItemPickerMenu>
	implements ContainerSlide.Sliding {
	@Unique
	private static final int BEVEL$TAB_WIDTH = 30;
	@Unique
	private static final int BEVEL$TAB_HEIGHT = 22;
	@Unique
	private static final int BEVEL$TAB_STEP = 21;
	/** How far a side tab reaches under the edge of the panel. */
	@Unique
	private static final int BEVEL$TAB_OVERLAP = 4;
	@Unique
	private static final int BEVEL$TRASH_X = 173;
	@Unique
	private static final int BEVEL$TRASH_Y = 90;

	@Shadow
	private static CreativeModeTab selectedTab;
	@Shadow
	private @Nullable Slot destroyItemSlot;
	@Shadow
	private boolean hasClickedOutside;

	private CreativeModeInventoryScreenMixin(final CreativeModeInventoryScreen.ItemPickerMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title);
	}

	@Override
	public int bevel$headroom() {
		return 28;
	}

	/** The bin sat at the end of the hotbar. There is room for it at the end of the row above. */
	@Override
	public boolean bevel$rehome(final Slot slot) {
		if (slot != this.destroyItemSlot) {
			return false;
		}

		slot.x = BEVEL$TRASH_X;
		slot.y = BEVEL$TRASH_Y;
		return true;
	}

	/** Draws the slot of the bin in its new place, copied from where the texture has it. */
	@Inject(
		method = "extractBackground",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V",
			shift = At.Shift.AFTER
		)
	)
	private void bevel$extractBin(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		if (this.bevel$merged() && selectedTab.getType() == CreativeModeTab.Type.INVENTORY) {
			graphics.blit(
				RenderPipelines.GUI_TEXTURED,
				selectedTab.getBackgroundTexture(),
				this.leftPos + BEVEL$TRASH_X - 1,
				this.topPos + BEVEL$TRASH_Y - 1,
				172.0F,
				111.0F,
				18,
				18,
				256,
				256
			);
		}
	}

	/** The scroll bar ends with the last row of items instead of beside the hotbar. */
	@ModifyConstant(method = {"extractBackground", "insideScrollbar", "mouseDragged"}, constant = @Constant(intValue = 112))
	private int bevel$shortenScrollbar(final int height) {
		return this.bevel$merged() ? 89 : height;
	}

	/** Centres the name of the tab, except where the search field is next to it. */
	@ModifyArg(
		method = "extractLabels",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"),
		index = 2
	)
	private int bevel$centreTitle(final int x) {
		return selectedTab.getType() == CreativeModeTab.Type.SEARCH ? x : (this.imageWidth - this.font.width(selectedTab.getDisplayName())) / 2;
	}

	/** The game remembers the answer in a field as well, so both are set. */
	@ModifyReturnValue(method = "hasClickedOutside", at = @At("RETURN"))
	private boolean bevel$hotbarIsInside(final boolean outside, final double x, final double y, final int left, final int top) {
		if (this.bevel$merged()) {
			this.hasClickedOutside = ContainerSlide.clickedOutside(outside, x, y);
			return this.hasClickedOutside;
		}

		return outside;
	}

	/** Whether a tab is one of those that moved to the sides. */
	@Unique
	private boolean bevel$onSide(final CreativeModeTab tab) {
		return this.bevel$merged() && tab.row() == CreativeModeTab.Row.BOTTOM;
	}

	/** The left of a side tab, measured from the left of the panel. */
	@Unique
	private int bevel$sideTabX(final CreativeModeTab tab) {
		return tab.isAlignedRight() ? this.imageWidth - BEVEL$TAB_OVERLAP : BEVEL$TAB_OVERLAP - BEVEL$TAB_WIDTH;
	}

	/** Tabs on the left run down from the top, tabs on the right run up from the bottom. */
	@Unique
	private int bevel$sideTabY(final CreativeModeTab tab) {
		return tab.isAlignedRight() ? 85 - (6 - tab.column()) * BEVEL$TAB_STEP : 1 + tab.column() * BEVEL$TAB_STEP;
	}

	/** Whether a point, measured from the panel, is on the visible part of a side tab. */
	@Unique
	private boolean bevel$overSideTab(final CreativeModeTab tab, final double x, final double y) {
		int left = this.bevel$sideTabX(tab) + (tab.isAlignedRight() ? BEVEL$TAB_OVERLAP : 0);
		int top = this.bevel$sideTabY(tab);
		return x >= left && x < left + BEVEL$TAB_WIDTH - BEVEL$TAB_OVERLAP && y >= top && y < top + BEVEL$TAB_STEP;
	}

	/** Makes side tabs clickable where they are now. */
	@Inject(method = "checkTabClicked", at = @At("HEAD"), cancellable = true)
	private void bevel$clickSideTab(final CreativeModeTab tab, final double x, final double y, final CallbackInfoReturnable<Boolean> cir) {
		if (this.bevel$onSide(tab)) {
			cir.setReturnValue(this.bevel$overSideTab(tab, x, y));
		}
	}

	/** Shows the name of the side tab under the pointer. */
	@Inject(method = "checkTabHovering", at = @At("HEAD"), cancellable = true)
	private void bevel$hoverSideTab(
		final GuiGraphicsExtractor graphics, final CreativeModeTab tab, final int x, final int y, final CallbackInfoReturnable<Boolean> cir
	) {
		if (this.bevel$onSide(tab)) {
			boolean hovering = this.bevel$overSideTab(tab, x - this.leftPos, y - this.topPos);
			if (hovering) {
				graphics.setTooltipForNextFrame(this.font, tab.getDisplayName(), x, y);
			}

			cir.setReturnValue(hovering);
		}
	}

	/** Draws a side tab with its icon. The panel is drawn later and covers the end that reaches under it. */
	@Inject(method = "extractTabButton", at = @At("HEAD"), cancellable = true)
	private void bevel$extractSideTab(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final CreativeModeTab tab, final CallbackInfo ci) {
		if (!this.bevel$onSide(tab)) {
			return;
		}

		ci.cancel();
		boolean selected = tab == selectedTab;
		if (!selected && this.bevel$overSideTab(tab, mouseX - this.leftPos, mouseY - this.topPos)) {
			graphics.requestCursor(CursorTypes.POINTING_HAND);
		}

		int x = this.leftPos + this.bevel$sideTabX(tab);
		int y = this.topPos + this.bevel$sideTabY(tab);
		String side = tab.isAlignedRight() ? "right" : "left";
		Identifier sprite = Identifier.fromNamespaceAndPath(Bevel.ID, "creative_tab_" + side + (selected ? "_selected" : ""));
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, BEVEL$TAB_WIDTH, BEVEL$TAB_HEIGHT);
		graphics.item(tab.getIconItem(), x + (tab.isAlignedRight() ? 8 : 6), y + 3);
	}
}
