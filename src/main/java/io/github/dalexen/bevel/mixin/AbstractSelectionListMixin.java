package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.LayoutScreen;
import io.github.dalexen.bevel.Palette;
import io.github.dalexen.bevel.SettingsRail;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws list rows as cards: a soft fill on hover, and an accent stripe on the selected one. */
@Mixin(AbstractSelectionList.class)
abstract class AbstractSelectionListMixin<E extends AbstractSelectionList.Entry<E>> {
	@Shadow
	private @Nullable E hovered;

	@Shadow
	public abstract @Nullable E getSelected();

	@Shadow
	protected abstract boolean entriesCanBeSelected();

	@Shadow
	public abstract void updateSizeAndPosition(int width, int height, int x, int y);

	/** Lights up the row under the pointer. */
	@Inject(method = "extractItem", at = @At("HEAD"))
	private void bevel$hoverCard(
		final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final E entry, final CallbackInfo ci
	) {
		if (this.entriesCanBeSelected() && this.hovered == entry && this.getSelected() != entry) {
			bevel$card(graphics, entry, Palette.alpha(Palette.EDGE, 0x50));
		}
	}

	/** Replaces the white outline of the selected row. */
	@Inject(method = "extractSelection", at = @At("HEAD"), cancellable = true)
	private void bevel$selectedCard(final GuiGraphicsExtractor graphics, final E entry, final int outlineColor, final CallbackInfo ci) {
		boolean focused = outlineColor == -1;
		bevel$card(graphics, entry, Palette.alpha(Palette.PANEL, 0xF0));
		int left = entry.getX();
		int bottom = entry.getY() + entry.getHeight();
		graphics.fill(left, entry.getY() + 1, left + 2, bottom - 1, focused ? Palette.ACCENT : Palette.ACCENT_DARK);
		graphics.fill(left + 2, bottom - 1, left + entry.getWidth() - 1, bottom, Palette.OUTLINE);
		ci.cancel();
	}

	/** Lists on a settings screen start where the {@link SettingsRail} ends. */
	@Inject(method = "updateSize", at = @At("HEAD"), cancellable = true)
	private void bevel$sitBesideRail(final int width, final HeaderAndFooterLayout layout, final CallbackInfo ci) {
		int rail = SettingsRail.width(((LayoutScreen)layout).bevel$screen());
		if (rail > 0) {
			this.updateSizeAndPosition(width - rail, layout.getContentHeight(), rail, layout.getHeaderHeight());
			ci.cancel();
		}
	}

	/** A filled rectangle with its corner pixels missing. */
	@Unique
	private static void bevel$card(final GuiGraphicsExtractor graphics, final AbstractSelectionList.Entry<?> entry, final int color) {
		int x0 = entry.getX();
		int y0 = entry.getY();
		int x1 = x0 + entry.getWidth();
		int y1 = y0 + entry.getHeight();
		graphics.fill(x0 + 1, y0, x1 - 1, y0 + 1, color);
		graphics.fill(x0, y0 + 1, x1, y1 - 1, color);
		graphics.fill(x0 + 1, y1 - 1, x1 - 1, y1, color);
	}
}
