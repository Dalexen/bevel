package io.github.dalexen.bevel.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.dalexen.bevel.Recolour;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SpriteLoader.class)
abstract class SpriteLoaderMixin {
	@ModifyExpressionValue(
		method = "loadAndStitch",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/atlas/SpriteResourceLoader;create(Ljava/util/Set;)Lnet/minecraft/client/renderer/texture/atlas/SpriteResourceLoader;")
	)
	private SpriteResourceLoader bevel$recolour(final SpriteResourceLoader original) {
		return (id, resource) -> {
			SpriteContents contents = original.loadSprite(id, resource);
			if (contents != null) {
				Recolour.sprite(id, resource.sourcePackId(), ((SpriteContentsAccessor)contents).bevel$originalImage());
			}

			return contents;
		};
	}
}
