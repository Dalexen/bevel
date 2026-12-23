package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.HomeSlot;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Slot.class)
abstract class SlotMixin implements HomeSlot {
	@Unique
	private int bevel$homeX;
	@Unique
	private int bevel$homeY;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void bevel$rememberHome(final Container container, final int slot, final int x, final int y, final CallbackInfo ci) {
		this.bevel$homeX = x;
		this.bevel$homeY = y;
	}

	@Override
	public int bevel$homeX() {
		return this.bevel$homeX;
	}

	@Override
	public int bevel$homeY() {
		return this.bevel$homeY;
	}
}
