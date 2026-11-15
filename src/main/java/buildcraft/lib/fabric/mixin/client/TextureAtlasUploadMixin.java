package buildcraft.lib.fabric.mixin.client;

import buildcraft.lib.client.sprite.SpriteHolderRegistry;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureAtlas.class)
public abstract class TextureAtlasUploadMixin {
   @Inject(method = "upload", at = @At("TAIL"))
   private void buildcraft$onUpload(SpriteLoader.Preparations preparations, CallbackInfo ci) {
      SpriteHolderRegistry.onAtlasUploaded();
   }
}
