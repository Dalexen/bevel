package io.github.dalexen.bevel.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.realmsclient.gui.screens.RealmsNotificationsScreen;
import io.github.dalexen.bevel.Sidebar;
import io.github.dalexen.bevel.SidebarScreen;
import io.github.dalexen.bevel.SplashText;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Docks the title screen in the {@link Sidebar}: logo, splash, buttons, and the small icons at its foot. */
@Mixin(TitleScreen.class)
abstract class TitleScreenMixin extends Screen implements SidebarScreen {
	/** Where vanilla draws the top of the logo, and how tall it is with the edition line. */
	@Unique
	private static final int LOGO_Y = 30;
	@Unique
	private static final int LOGO_HEIGHT = 51;
	/** Room for the version text in the bottom corner. */
	@Unique
	private static final int VERSION_HEIGHT = 18;

	@Unique
	private final long bevel$openedAt = Util.getMillis();
	@Unique
	private Sidebar.Layout bevel$layout = new Sidebar.Layout(0, 0, false);
	@Unique
	private @Nullable AbstractWidget bevel$realms;

	@Shadow
	private @Nullable SplashRenderer splash;

	private TitleScreenMixin(final Component title) {
		super(title);
	}

	@Override
	public void bevel$arrange(final Font font, final List<AbstractWidget> widgets) {
		String realms = Component.translatable("menu.online").getString();
		this.bevel$realms = widgets.stream().filter(widget -> widget.getMessage().getString().equals(realms)).findFirst().orElse(null);
		// No gap is left when the splash is turned off, or when a resource pack has none.
		boolean hasSplash = this.splash != null && !this.minecraft.options.hideSplashTexts().get();
		int header = this.bevel$logoHeight() + (hasSplash ? SplashText.HEIGHT + 10 : 14);
		this.bevel$layout = Sidebar.arrange(this, font, widgets, header, VERSION_HEIGHT);
	}

	/** The height of the logo at the size that fits the panel. */
	@Unique
	private int bevel$logoHeight() {
		return (int)(LOGO_HEIGHT * Sidebar.logoScale(this));
	}

	/** Draws the panel over the panorama, and slides everything drawn after it in. */
	@Inject(
		method = "extractRenderState",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/TitleScreen;extractPanorama(Lnet/minecraft/client/gui/GuiGraphicsExtractor;F)V",
			shift = At.Shift.AFTER
		)
	)
	private void bevel$openSidebar(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(Sidebar.slide(this, this.bevel$openedAt), 0.0F);
		Sidebar.extractPanel(graphics, this);
		Sidebar.extractDockLine(graphics, this, this.bevel$layout);
	}

	/** Ends what {@link #bevel$openSidebar} started. */
	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void bevel$closeSidebar(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		graphics.pose().popMatrix();
	}

	/** Draws the logo at the top of the panel. */
	@WrapOperation(
		method = "extractRenderState",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/LogoRenderer;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IF)V")
	)
	private void bevel$moveLogo(
		final LogoRenderer logo, final GuiGraphicsExtractor graphics, final int width, final float alpha, final Operation<Void> original
	) {
		this.bevel$pushLogoSpace(graphics);
		original.call(logo, graphics, width, alpha);
		graphics.pose().popMatrix();
	}

	/** The splash moves to its own strip below the logo. See {@link SplashText}. */
	@WrapOperation(
		method = "extractRenderState",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/components/SplashRenderer;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;ILnet/minecraft/client/gui/Font;F)V"
		)
	)
	private void bevel$moveSplash(
		final SplashRenderer splash,
		final GuiGraphicsExtractor graphics,
		final int width,
		final Font font,
		final float alpha,
		final Operation<Void> original
	) {
		int room = Sidebar.contentWidth(this);
		float middleY = this.bevel$layout.headerTop() + this.bevel$logoHeight() + 4 + SplashText.HEIGHT / 2.0F;
		SplashText.extract(graphics, font, ((SplashRendererAccessor)splash).bevel$splash(), Sidebar.PADDING + room / 2.0F, middleY, room, alpha);
	}

	/** The news and invite icons are drawn at a fixed place, so follow the Realms button they belong to. */
	@WrapOperation(
		method = "extractRenderState",
		at = @At(
			value = "INVOKE",
			target = "Lcom/mojang/realmsclient/gui/screens/RealmsNotificationsScreen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"
		)
	)
	private void bevel$moveRealmsIcons(
		final RealmsNotificationsScreen icons,
		final GuiGraphicsExtractor graphics,
		final int mouseX,
		final int mouseY,
		final float a,
		final Operation<Void> original
	) {
		if (this.bevel$realms != null) {
			graphics.pose().pushMatrix();
			graphics.pose().translate(this.bevel$realms.getRight() - (this.width / 2 + 100), this.bevel$realms.getY() - (this.height / 4 + 96));
			original.call(icons, graphics, mouseX, mouseY, a);
			graphics.pose().popMatrix();
		}
	}

	/** Maps the spot where vanilla draws its logo onto the top of the sidebar. */
	@Unique
	private void bevel$pushLogoSpace(final GuiGraphicsExtractor graphics) {
		float scale = Sidebar.logoScale(this);
		graphics.pose().pushMatrix();
		graphics.pose().translate(Sidebar.PADDING, this.bevel$layout.headerTop());
		graphics.pose().scale(scale, scale);
		graphics.pose().translate(-(this.width / 2 - 128), -LOGO_Y);
	}
}
