package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.Recolour;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Has {@link Recolour} look at every texture that is loaded on its own, such as container backgrounds. */
@Mixin(TextureContents.class)
abstract class TextureContentsMixin {
	/** Repaints the image before it goes to the graphics card. */
	@Inject(method = "load", at = @At("RETURN"))
	private static void bevel$recolour(
		final ResourceManager resourceManager, final Identifier location, final CallbackInfoReturnable<TextureContents> cir
	) {
		if (location.getPath().startsWith("textures/gui/")) {
			resourceManager.getResource(location)
				.ifPresent(resource -> Recolour.texture(location, resource.sourcePackId(), cir.getReturnValue().image()));
		}
	}
}
