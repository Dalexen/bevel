package io.github.dalexen.bevel.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.dalexen.bevel.ContainerSlide;
import io.github.dalexen.bevel.HomeSlot;
import io.github.dalexen.bevel.Palette;
import io.github.dalexen.bevel.Recolour;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screens.inventory.CartographyTableScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sits containers on the hotbar, with the hotbar itself as their bottom row, and centres their names. */
@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin extends Screen implements ContainerSlide.Sliding {
	/** A hotbar this far off the middle of its panel, as in the trading screen, is lined up with the real one. */
	@Unique
	private static final int BEVEL$OFF_CENTRE = 20;

	/** Going from one container straight to the next, as server menus do, should not replay the motion. */
	@Unique
	private final long bevel$openedAt = Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?> ? 0L : Util.getMillis();
	@Unique
	private List<Slot> bevel$hotbar = List.of();
	@Unique
	private boolean bevel$merged;
	@Unique
	private boolean bevel$drawingHotbar;

	@Shadow
	@Final
	protected int imageWidth;
	@Shadow
	@Final
	protected int imageHeight;
	@Shadow
	@Final
	protected AbstractContainerMenu menu;
	@Shadow
	@Final
	protected Component playerInventoryTitle;
	@Shadow
	protected @Nullable Slot hoveredSlot;
	@Shadow
	protected int leftPos;
	@Shadow
	protected int topPos;

	private AbstractContainerScreenMixin(final Component title) {
		super(title);
	}

	@Shadow
	protected abstract void extractSlot(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY);

	@Shadow
	private void extractSlotHighlightBack(final GuiGraphicsExtractor graphics) {
	}

	@Shadow
	private void extractSlotHighlightFront(final GuiGraphicsExtractor graphics) {
	}

	/**
	 * Container screens centre themselves, and most work their position out again from the screen size each time they
	 * need it. Telling them a size whose middle is where they belong moves all of them, other mods' included.
	 */
	@Inject(method = "init", at = @At("HEAD"))
	private void bevel$sitOnHotbar(final CallbackInfo ci) {
		this.bevel$hotbar = this.bevel$findHotbar();
		this.bevel$merged = this.bevel$canMerge();
		if (this.bevel$merged) {
			int top = ContainerSlide.hotbarTop() - this.bevel$cut();
			this.height = 2 * top + this.imageHeight;
			int middle = this.bevel$hotbarMiddle();
			if (Math.abs(middle - this.imageWidth / 2) > BEVEL$OFF_CENTRE) {
				this.width = 2 * Math.max(ContainerSlide.screenWidth() / 2 - middle, 0) + this.imageWidth;
			}
		}
	}

	@Inject(method = "init", at = @At("RETURN"))
	private void bevel$placeSlotsAtOnce(final CallbackInfo ci) {
		this.bevel$placeSlots();
	}

	/** The lowest row of nine slots that belong to the player. Empty if the menu has none. */
	@Unique
	private List<Slot> bevel$findHotbar() {
		int lowest = Integer.MIN_VALUE;
		for (Slot slot : this.menu.slots) {
			if (slot.container instanceof Inventory) {
				lowest = Math.max(lowest, ((HomeSlot)slot).bevel$homeY());
			}
		}

		List<Slot> row = new ArrayList<>(9);
		for (Slot slot : this.menu.slots) {
			if (slot.container instanceof Inventory && ((HomeSlot)slot).bevel$homeY() == lowest) {
				row.add(slot);
			}
		}

		return row.size() == 9 ? row : List.of();
	}

	@Unique
	private boolean bevel$canMerge() {
		if (this.bevel$hotbar.isEmpty() || this.minecraft.player == null || this.minecraft.player.isSpectator()) {
			return false;
		}

		int cut = this.bevel$cut();
		if (cut <= 0 || cut > ContainerSlide.hotbarTop()) {
			return false;
		}

		for (Slot slot : this.menu.slots) {
			if (((HomeSlot)slot).bevel$homeY() + 16 > cut && !this.bevel$hotbar.contains(slot) && !this.bevel$rehome(slot)) {
				return false;
			}
		}

		return true;
	}

	/** How much of the panel shows above the hotbar: everything down to its own hotbar row. */
	@Unique
	private int bevel$cut() {
		return ((HomeSlot)this.bevel$hotbar.getFirst()).bevel$homeY();
	}

	@Unique
	private int bevel$hotbarMiddle() {
		return ((HomeSlot)this.bevel$hotbar.getFirst()).bevel$homeX() + 80;
	}

	@Unique
	private void bevel$placeSlots() {
		for (Slot slot : this.menu.slots) {
			slot.x = ((HomeSlot)slot).bevel$homeX();
			slot.y = ((HomeSlot)slot).bevel$homeY();
			if (this.bevel$merged && slot.y + 16 > this.bevel$cut()) {
				this.bevel$rehome(slot);
			}
		}

		if (this.bevel$merged) {
			int x = ContainerSlide.screenWidth() / 2 - 88 - this.leftPos;
			for (Slot slot : this.bevel$hotbar) {
				slot.x = x;
				slot.y = ContainerSlide.hotbarTop() + 3 - this.topPos;
				x += 20;
			}
		}
	}

	@Override
	public void bevel$startFrame() {
		// The creative inventory swaps its slots for new ones when you change tab.
		List<Slot> hotbar = this.bevel$findHotbar();
		if (!hotbar.isEmpty()) {
			this.bevel$hotbar = hotbar;
		}

		this.bevel$placeSlots();
		this.bevel$moveBook(this.bevel$slideY() == 0);
	}

	@Override
	public boolean bevel$merged() {
		return this.bevel$merged;
	}

	@Override
	public int bevel$slideY() {
		return ContainerSlide.offset(this.bevel$openedAt, ContainerSlide.hotbarTop() - this.topPos + this.bevel$headroom());
	}

	@Override
	public int bevel$barsLift() {
		// Not worked out from the clock again, so the bars cannot run ahead of the panel within a frame.
		return this.bevel$cut() + this.bevel$headroom() - ContainerSlide.currentY();
	}

	/** The real bottom edge of the panel is behind the hotbar, so it gets a new one that rests on the hotbar. */
	@Override
	public void bevel$extractFoot(final GuiGraphicsExtractor graphics) {
		int left = this.leftPos + ContainerSlide.currentX();
		int right = left + this.imageWidth;
		int bottom = ContainerSlide.hotbarTop();
		boolean dark = Recolour.panelsAreDark();
		graphics.fill(left + 2, bottom - 3, right - 1, bottom - 1, dark ? Palette.SHADOW : 0xFF555555);
		graphics.fill(left + 1, bottom - 1, right - 1, bottom, dark ? Palette.OUTLINE : 0xFF000000);
	}

	@Override
	public void bevel$extractHotbarSlots(final GuiGraphicsExtractor graphics) {
		this.bevel$drawingHotbar = true;
		graphics.pose().pushMatrix();
		graphics.pose().translate(this.leftPos, this.topPos);
		boolean hovered = this.bevel$hotbar.contains(this.hoveredSlot);
		if (hovered) {
			this.extractSlotHighlightBack(graphics);
		}

		for (Slot slot : this.bevel$hotbar) {
			if (slot.isActive()) {
				this.extractSlot(graphics, slot, -1, -1);
			}
		}

		if (hovered) {
			this.extractSlotHighlightFront(graphics);
		}

		graphics.pose().popMatrix();
		this.bevel$drawingHotbar = false;
	}

	@Unique
	private boolean bevel$leaveToHotbar(final @Nullable Slot slot) {
		return this.bevel$merged && !this.bevel$drawingHotbar && this.bevel$hotbar.contains(slot);
	}

	@Inject(method = "extractSlot", at = @At("HEAD"), cancellable = true)
	private void bevel$skipHotbarSlot(final GuiGraphicsExtractor graphics, final Slot slot, final int mouseX, final int mouseY, final CallbackInfo ci) {
		if (this.bevel$leaveToHotbar(slot)) {
			ci.cancel();
		}
	}

	@Inject(method = {"extractSlotHighlightBack", "extractSlotHighlightFront"}, at = @At("HEAD"), cancellable = true)
	private void bevel$skipHotbarHighlight(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
		if (this.bevel$leaveToHotbar(this.hoveredSlot)) {
			ci.cancel();
		}
	}

	@WrapOperation(
		method = {"mouseClicked", "mouseReleased"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;hasClickedOutside(DDII)Z")
	)
	private boolean bevel$hotbarIsInside(
		final AbstractContainerScreen<?> screen, final double x, final double y, final int left, final int top, final Operation<Boolean> original
	) {
		boolean outside = original.call(screen, x, y, left, top);
		return this.bevel$merged ? ContainerSlide.clickedOutside(outside, x, y) : outside;
	}

	@ModifyArg(
		method = "extractLabels",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V", ordinal = 0),
		index = 2
	)
	private int bevel$centreTitle(final int x) {
		return (this.imageWidth - this.font.width(this.title)) / 2;
	}

	@ModifyArg(
		method = "extractLabels",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V", ordinal = 1),
		index = 2
	)
	private int bevel$centreInventoryTitle(final int x) {
		if ((Object)this instanceof CartographyTableScreen || (Object)this instanceof BrewingStandScreen) {
			// The map and the middle bottle are in the way.
			return x;
		}

		int middle = this.bevel$hotbar.isEmpty() ? this.imageWidth / 2 : this.bevel$hotbarMiddle();
		return middle - this.font.width(this.playerInventoryTitle) / 2;
	}
}
