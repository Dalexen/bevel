package io.github.dalexen.bevel.mixin;

import io.github.dalexen.bevel.Recolour;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TextureContents.class)
abstract class TextureContentsMixin {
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
