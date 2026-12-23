package io.github.dalexen.bevel.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reaches the pixels of a sprite before they go into the atlas. */
@Mixin(SpriteContents.class)
interface SpriteContentsAccessor {
	/** The image as it was loaded. Changes to it end up on screen. */
	@Accessor("originalImage")
	NativeImage bevel$originalImage();
}
