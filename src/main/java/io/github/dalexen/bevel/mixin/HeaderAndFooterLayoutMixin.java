package io.github.dalexen.bevel.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.dalexen.bevel.LayoutScreen;
import io.github.dalexen.bevel.SettingsRail;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fits the title, contents and buttons of a settings screen beside the {@link SettingsRail}. */
@Mixin(HeaderAndFooterLayout.class)
abstract class HeaderAndFooterLayoutMixin implements LayoutScreen {
	@Shadow
	@Final
	private FrameLayout headerFrame;
	@Shadow
	@Final
	private FrameLayout footerFrame;
	@Shadow
	@Final
	private FrameLayout contentsFrame;
	@Shadow
	@Final
	private Screen screen;

	@Override
	public Screen bevel$screen() {
		return this.screen;
	}

	/** Centres everything in the space beside the rail. */
	@ModifyExpressionValue(
		method = "arrangeElements",
		at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/Screen;width:I", opcode = Opcodes.GETFIELD)
	)
	private int bevel$leaveRoomForRail(final int width) {
		return width - SettingsRail.width(this.screen);
	}

	/** Moves everything past the rail, once it has been laid out. */
	@Inject(method = "arrangeElements", at = @At("RETURN"))
	private void bevel$moveBesideRail(final CallbackInfo ci) {
		int rail = SettingsRail.width(this.screen);
		this.headerFrame.setX(rail);
		this.contentsFrame.setX(rail);
		this.footerFrame.setX(rail);
	}
}
