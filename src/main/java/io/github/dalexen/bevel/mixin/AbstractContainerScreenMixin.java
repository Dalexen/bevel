package io.github.dalexen.bevel.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.dalexen.bevel.ContainerSlide;
import io.github.dalexen.bevel.HomeSlot;
import io.github.dalexen.bevel.Palette;
import io.github.dalexen.bevel.Recolour;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screens.inventory.CartographyTableScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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

	/** The width of nearly every vanilla container, and how much each side needs to be as wide as the hotbar. */
	@Unique
	private static final int BEVEL$USUAL_WIDTH = 176;
	@Unique
	private static final int BEVEL$MARGIN = (ContainerSlide.HOTBAR_WIDTH - BEVEL$USUAL_WIDTH) / 2;
	/** The border of a panel with the pixel that rounds its corners. The column next to it is plain in every container. */
	@Unique
	private static final int BEVEL$EDGE = 4;
	/** Slots are 18 pixels apart in a container, but 20 on the hotbar. */
	@Unique
	private static final int BEVEL$SLOT_STEP = 18;
	@Unique
	private static final int BEVEL$HOTBAR_STEP = 20;
	/** One bit for each of the nine columns. */
	@Unique
	private static final int BEVEL$FULL_ROW = 0b111111111;
	@Unique
	private static final Identifier BEVEL$SLOT = Identifier.withDefaultNamespace("container/slot");

	/** Going from one container straight to the next, as server menus do, should not replay the motion. */
	@Unique
	private final long bevel$openedAt = Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?> ? 0L : Util.getMillis();
	@Unique
	private List<Slot> bevel$hotbar = List.of();
	@Unique
	private boolean bevel$merged;
	@Unique
	private boolean bevel$drawingHotbar;
	/** Whether the panel is one that Bevel may widen. Known for certain once its texture has been drawn. */
	@Unique
	private boolean bevel$ownPanel = Recolour.panelsAreDark();
	/** The heights of the rows whose slots line up with the hotbar. */
	@Unique
	private final Set<Integer> bevel$wideRows = new HashSet<>();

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

	/** A click can arrive before the first frame, so the slots are put in place right away. */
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

	/** Whether the hotbar can stand in for the bottom row. It cannot if anything else would end up behind it. */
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

	/** The middle of the panel's own hotbar row, measured from the left of the panel. */
	@Unique
	private int bevel$hotbarMiddle() {
		return ((HomeSlot)this.bevel$hotbar.getFirst()).bevel$homeX() + 80;
	}

	/** Whether this container has room for rows of slots as wide as the hotbar. */
	@Unique
	private boolean bevel$canWiden() {
		return this.bevel$merged && this.bevel$ownPanel && (this.imageWidth == BEVEL$USUAL_WIDTH || (Object)this instanceof BeaconScreen);
	}

	/** Which hotbar column a slot is in the same place as, or -1. */
	@Unique
	private int bevel$column(final Slot slot) {
		int offset = ((HomeSlot)slot).bevel$homeX() - ((HomeSlot)this.bevel$hotbar.getFirst()).bevel$homeX();
		return offset >= 0 && offset % BEVEL$SLOT_STEP == 0 && offset / BEVEL$SLOT_STEP < 9 ? offset / BEVEL$SLOT_STEP : -1;
	}

	/** Finds the rows of nine directly above the hotbar's columns: the inventory, and the contents of chests. */
	@Unique
	private void bevel$findWideRows() {
		this.bevel$wideRows.clear();
		if (!this.bevel$canWiden()) {
			return;
		}

		Map<Integer, Integer> columns = new HashMap<>();
		for (Slot slot : this.menu.slots) {
			int column = this.bevel$column(slot);
			// A slot between the columns spoils its row.
			columns.merge(((HomeSlot)slot).bevel$homeY(), column < 0 ? ~BEVEL$FULL_ROW : 1 << column, (a, b) -> a | b);
		}

		columns.forEach((y, found) -> {
			if (found == BEVEL$FULL_ROW && y + 16 <= this.bevel$cut()) {
				this.bevel$wideRows.add(y);
			}
		});
	}

	/** Where a column of a wide row goes, measured from the left of the panel. */
	@Unique
	private int bevel$wideX(final int column) {
		return this.imageWidth / 2 - 88 + column * BEVEL$HOTBAR_STEP;
	}

	@Override
	public int bevel$margin() {
		return this.bevel$canWiden() && this.imageWidth == BEVEL$USUAL_WIDTH ? BEVEL$MARGIN : 0;
	}

	@Override
	public void bevel$widenPanel(
		final GuiGraphicsExtractor graphics, final Identifier texture, final int x, final int y, final float u, final float v,
		final int width, final int height, final int textureWidth, final int textureHeight
	) {
		if (x != this.leftPos || u != 0.0F || width != this.imageWidth) {
			return;
		}

		this.bevel$ownPanel = texture.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) && Recolour.isRepainted(texture);
		int margin = this.bevel$margin();
		if (margin > 0) {
			// Both edges are drawn again further out, and the plain column beside each one is repeated over the old edge.
			int inner = width - BEVEL$EDGE;
			graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x - margin, y, 0.0F, v, BEVEL$EDGE, height, textureWidth, textureHeight);
			graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x + inner + margin, y, inner, v, BEVEL$EDGE, height, textureWidth, textureHeight);
			for (int i = 0; i < margin; i++) {
				graphics.blit(
					RenderPipelines.GUI_TEXTURED, texture, x + BEVEL$EDGE - margin + i, y, BEVEL$EDGE, v, 1, height, textureWidth, textureHeight
				);
				graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x + inner + i, y, inner - 1, v, 1, height, textureWidth, textureHeight);
			}
		}

		if (this.bevel$canWiden()) {
			int oldLeft = x + ((HomeSlot)this.bevel$hotbar.getFirst()).bevel$homeX() - 1;
			for (int row : this.bevel$wideRows) {
				int top = this.topPos + row - 1;
				if (top >= y && top + BEVEL$SLOT_STEP <= y + height) {
					graphics.fill(oldLeft, top, oldLeft + 9 * BEVEL$SLOT_STEP, top + BEVEL$SLOT_STEP, Palette.PANEL);
					for (int column = 0; column < 9; column++) {
						graphics.blitSprite(
							RenderPipelines.GUI_TEXTURED, BEVEL$SLOT, x + this.bevel$wideX(column) - 1, top, BEVEL$SLOT_STEP, BEVEL$SLOT_STEP
						);
					}
				}
			}
		}
	}

	/** Puts every slot where it is drawn and clicked: on the hotbar, in a wide row, or where the menu wanted it. */
	@Unique
	private void bevel$placeSlots() {
		this.bevel$findWideRows();
		for (Slot slot : this.menu.slots) {
			slot.x = ((HomeSlot)slot).bevel$homeX();
			slot.y = ((HomeSlot)slot).bevel$homeY();
			if (this.bevel$merged && slot.y + 16 > this.bevel$cut()) {
				this.bevel$rehome(slot);
			} else if (this.bevel$wideRows.contains(slot.y)) {
				slot.x = this.bevel$wideX(this.bevel$column(slot));
			}
		}

		if (this.bevel$merged) {
			int x = ContainerSlide.screenWidth() / 2 - 88 - this.leftPos;
			for (Slot slot : this.bevel$hotbar) {
				slot.x = x;
				slot.y = ContainerSlide.hotbarTop() + 3 - this.topPos;
				x += BEVEL$HOTBAR_STEP;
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
		int left = this.leftPos + ContainerSlide.currentX() - this.bevel$margin();
		int right = left + this.imageWidth + 2 * this.bevel$margin();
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

	/** Whether a slot is drawn along with the hotbar instead of along with the panel. */
	@Unique
	private boolean bevel$leaveToHotbar(final @Nullable Slot slot) {
		return this.bevel$merged && !this.bevel$drawingHotbar && this.bevel$hotbar.contains(slot);
	}

	/** Keeps hotbar slots from being drawn twice. */
	@Inject(method = "extractSlot", at = @At("HEAD"), cancellable = true)
	private void bevel$skipHotbarSlot(final GuiGraphicsExtractor graphics, final Slot slot, final int mouseX, final int mouseY, final CallbackInfo ci) {
		if (this.bevel$leaveToHotbar(slot)) {
			ci.cancel();
		}
	}

	/** Keeps the highlight of a hotbar slot from being drawn twice. */
	@Inject(method = {"extractSlotHighlightBack", "extractSlotHighlightFront"}, at = @At("HEAD"), cancellable = true)
	private void bevel$skipHotbarHighlight(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
		if (this.bevel$leaveToHotbar(this.hoveredSlot)) {
			ci.cancel();
		}
	}

	/** Decides whether a click throws the carried item. The panel is no longer the shape the game thinks it is. */
	@WrapOperation(
		method = {"mouseClicked", "mouseReleased"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;hasClickedOutside(DDII)Z")
	)
	private boolean bevel$hotbarIsInside(
		final AbstractContainerScreen<?> screen, final double x, final double y, final int left, final int top, final Operation<Boolean> original
	) {
		int margin = this.bevel$margin();
		boolean onMargin = margin > 0 && x >= left - margin && x < left + this.imageWidth + margin && y >= top && y < top + this.imageHeight;
		// Without this, a click on the widened edge would throw the carried item away.
		boolean outside = !onMargin && original.call(screen, x, y, left, top);
		return this.bevel$merged ? ContainerSlide.clickedOutside(outside, x, y) : outside;
	}

	/** Centres the name of the container. */
	@ModifyArg(
		method = "extractLabels",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V", ordinal = 0),
		index = 2
	)
	private int bevel$centreTitle(final int x) {
		return (this.imageWidth - this.font.width(this.title)) / 2;
	}

	/** Centres the word Inventory above the inventory, where nothing is in its way. */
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
