package io.github.dalexen.bevel.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets an open container draw the hotbar and the bars itself, above the shade. */
@Mixin(Hud.class)
public interface HudInvoker {
	/** Draws the hotbar, the bars and the off hand slot. */
	@Invoker("extractHotbarAndDecorations")
	void bevel$extractHotbarAndDecorations(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
}
