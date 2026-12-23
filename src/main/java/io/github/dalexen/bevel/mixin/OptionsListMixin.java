package io.github.dalexen.bevel.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives every setting a line of its own, so that names and values have room to line up. */
@Mixin(OptionsList.class)
abstract class OptionsListMixin {
	/** Room beside the rows for the scroll bar, on both sides so that the rows stay in the middle. */
	@Unique
	private static final int BEVEL$SIDES = 28;
	@Unique
	private static final int BEVEL$NARROWEST = 200;
	@Unique
	private static final int BEVEL$WIDEST = 340;

	@Shadow
	public abstract void addBig(OptionInstance<?> option);

	@Shadow
	public abstract void addSmall(AbstractWidget first, @Nullable AbstractWidget second);

	@Shadow
	public abstract void addSmall(AbstractWidget first, OptionInstance<?> firstOption, @Nullable AbstractWidget second);

	/** Splits what the game would show in two columns. */
	@Inject(method = "addSmall([Lnet/minecraft/client/OptionInstance;)V", at = @At("HEAD"), cancellable = true)
	private void bevel$oneOptionPerRow(final OptionInstance<?>[] options, final CallbackInfo ci) {
		ci.cancel();
		for (OptionInstance<?> option : options) {
			this.addBig(option);
		}
	}

	/** Splits a pair of widgets over two rows. */
	@Inject(
		method = "addSmall(Lnet/minecraft/client/gui/components/AbstractWidget;Lnet/minecraft/client/gui/components/AbstractWidget;)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void bevel$oneWidgetPerRow(final AbstractWidget first, final @Nullable AbstractWidget second, final CallbackInfo ci) {
		if (second != null) {
			ci.cancel();
			this.addSmall(first, null);
			this.addSmall(second, null);
		}
	}

	/** The option is passed on, because the game looks its widget up by it later. */
	@Inject(
		method = "addSmall(Lnet/minecraft/client/gui/components/AbstractWidget;Lnet/minecraft/client/OptionInstance;Lnet/minecraft/client/gui/components/AbstractWidget;)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void bevel$oneWidgetPerRow(
		final AbstractWidget first, final OptionInstance<?> firstOption, final @Nullable AbstractWidget second, final CallbackInfo ci
	) {
		if (second != null) {
			ci.cancel();
			this.addSmall(first, firstOption, null);
			this.addSmall(second, null);
		}
	}

	/** Makes the rows as wide as the list allows. */
	@ModifyReturnValue(method = "getRowWidth", at = @At("RETURN"))
	private int bevel$fitRows(final int width) {
		return Mth.clamp(((AbstractSelectionList<?>)(Object)this).getWidth() - BEVEL$SIDES, BEVEL$NARROWEST, BEVEL$WIDEST);
	}
}
