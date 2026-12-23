package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.SettingStyle;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Lets every widget remember which {@link SettingStyle} it is drawn in. */
@Mixin(AbstractWidget.class)
abstract class AbstractWidgetMixin implements SettingStyle.Holder {
	@Unique
	private SettingStyle bevel$style = SettingStyle.NORMAL;

	@Override
	public SettingStyle bevel$style() {
		return this.bevel$style;
	}

	@Override
	public void bevel$setStyle(final SettingStyle style) {
		this.bevel$style = style;
	}
}
