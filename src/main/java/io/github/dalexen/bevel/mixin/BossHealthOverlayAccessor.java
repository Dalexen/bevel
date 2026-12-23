package io.github.dalexen.bevel.mixin;

import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Counts the boss bars, so that the player list can start below them. */
@Mixin(BossHealthOverlay.class)
public interface BossHealthOverlayAccessor {
	/** The boss bars on screen, by id. */
	@Accessor("events")
	Map<UUID, LerpingBossEvent> bevel$events();
}
