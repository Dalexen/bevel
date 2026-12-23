package io.github.dalexen.bevel.test.mixin;

import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(PlayerInfo.class)
public interface PlayerLatency {
	@Invoker
	void callSetLatency(int latency);
}
