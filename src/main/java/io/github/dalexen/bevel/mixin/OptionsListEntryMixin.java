package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.SettingStyle;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.OptionsList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stretches a setting across its row. Rows that a mod filled with several widgets share the width between them. */
@Mixin(targets = "net.minecraft.client.gui.components.OptionsList$Entry")
abstract class OptionsListEntryMixin {
	@Unique
	private static final int BEVEL$GAP = 6;

	@Shadow
	@Final
	private List<OptionsList.OptionInstanceWidget> children;

	/** Places the widgets of the row by the width of the row. The game places them by the middle of the screen. */
	@Inject(method = "extractContent", at = @At("HEAD"), cancellable = true)
	private void bevel$extractRow(
		final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final boolean hovered, final float a, final CallbackInfo ci
	) {
		ci.cancel();
		AbstractSelectionList.Entry<?> entry = (AbstractSelectionList.Entry<?>)(Object)this;
		int count = Math.max(this.children.size(), 1);
		int width = (entry.getContentWidth() - BEVEL$GAP * (count - 1)) / count;
		int x = entry.getContentX();
		for (OptionsList.OptionInstanceWidget child : this.children) {
			AbstractWidget widget = child.widget();
			SettingStyle.set(widget, SettingStyle.ROW);
			widget.setPosition(x, entry.getContentY());
			widget.setWidth(width);
			widget.extractRenderState(graphics, mouseX, mouseY, a);
			x += width + BEVEL$GAP;
		}
	}
}
