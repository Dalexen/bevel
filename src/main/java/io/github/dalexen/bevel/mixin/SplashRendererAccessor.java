package io.github.dalexen.bevel.mixin;

import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads the text that the game, or a resource pack's {@code splashes.txt}, chose for the title screen. */
@Mixin(SplashRenderer.class)
public interface SplashRendererAccessor {
	/** The text with its colour and formatting. */
	@Accessor("splash")
	Component bevel$splash();
}
