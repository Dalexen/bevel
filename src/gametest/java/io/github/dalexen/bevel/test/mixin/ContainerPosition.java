package io.github.dalexen.bevel.test.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface ContainerPosition {
	@Accessor
	int getLeftPos();

	@Accessor
	int getTopPos();
}
