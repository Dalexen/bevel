package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.SettingStyle;
import io.github.dalexen.bevel.SettingsRail;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Turns the main options screen into two columns of large tiles with icons, field of view first. */
@Mixin(OptionsScreen.class)
abstract class OptionsScreenMixin extends Screen {
	@Unique
	private static final int BEVEL$HEADER = 28;
	/** The same as the footer of the vanilla layout, where the Done button stays. */
	@Unique
	private static final int BEVEL$FOOTER = 33;
	@Unique
	private static final int BEVEL$GAP = 4;
	@Unique
	private static final int BEVEL$WIDEST = 380;

	private OptionsScreenMixin(final Component title) {
		super(title);
	}

	/** Runs after the vanilla layout, which also happens when the window changes size. */
	@Inject(method = "repositionElements", at = @At("RETURN"))
	private void bevel$arrangeTiles(final CallbackInfo ci) {
		List<AbstractWidget> tiles = new ArrayList<>();
		this.children().forEach(child -> {
			if (child instanceof AbstractSliderButton slider) {
				tiles.add(slider);
			} else if (child instanceof StringWidget title) {
				title.setY((BEVEL$HEADER - title.getHeight()) / 2);
			}
		});
		List<AbstractButton> categories = SettingsRail.categories((OptionsScreen)(Object)this);
		tiles.addAll(categories);

		int rows = Math.max(Mth.positiveCeilDiv(tiles.size(), 2), 1);
		int room = this.height - BEVEL$HEADER - BEVEL$FOOTER;
		int height = Mth.clamp(room / rows - BEVEL$GAP, 16, 28);
		int width = (Math.min(this.width - 24, BEVEL$WIDEST) - BEVEL$GAP) / 2;
		int left = (this.width - 2 * width - BEVEL$GAP) / 2;
		int top = BEVEL$HEADER + Math.max(room - rows * (height + BEVEL$GAP), 0) / 2;
		for (int i = 0; i < tiles.size(); i++) {
			AbstractWidget tile = tiles.get(i);
			SettingStyle.set(tile, SettingStyle.TILE);
			tile.setRectangle(width, height, left + i % 2 * (width + BEVEL$GAP), top + i / 2 * (height + BEVEL$GAP));
		}
	}
}
