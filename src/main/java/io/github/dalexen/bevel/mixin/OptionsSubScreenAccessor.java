package io.github.dalexen.bevel.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Tells which screen a settings screen goes back to. */
@Mixin(OptionsSubScreen.class)
public interface OptionsSubScreenAccessor {
	/** The screen that opened this one. */
	@Accessor("lastScreen")
	Screen bevel$lastScreen();
}
