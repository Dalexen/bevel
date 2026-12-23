package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.ContainerSlide;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin extends Screen implements ContainerSlide.Sliding {
	/** Going from one container straight to the next, as server menus do, should not replay the motion. */
	@Unique
	private final long bevel$openedAt = Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?> ? 0L : Util.getMillis();

	@Shadow
	protected int topPos;

	private AbstractContainerScreenMixin(final Component title) {
		super(title);
	}

	@Override
	public int bevel$slideOffset() {
		return ContainerSlide.offset(this.bevel$openedAt, this.height, this.topPos);
	}
}
