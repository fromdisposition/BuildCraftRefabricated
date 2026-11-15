package buildcraft.lib.fabric.mixin.client;

import buildcraft.lib.client.fluid.FluidWorldRenderer;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererBcFluidMixin {
   //? if < 26.3 {
   /*@Final
   @Shadow
   private Minecraft minecraft;
   *///?}

   // renderScreenEffect (1.21.10-26.1) is renamed submit in 26.2, then reworked in 26.3 into a TAIL
   // injection over player/camera render states; each branch below matches its version's name and signature.
   //? if >= 26.3 {
   @Inject(method = "submit", at = @At("TAIL"))
   private void buildcraft$renderBcFluidOverlay(
      float partialTicks,
      SubmitNodeCollector submitNodeCollector,
      net.minecraft.client.renderer.state.level.PlayerRenderState playerRenderState,
      net.minecraft.client.renderer.state.level.CameraRenderState cameraRenderState,
      boolean hideGui,
      CallbackInfo ci
   ) {
      FluidWorldRenderer.renderSubmergedOverlay(Minecraft.getInstance(), new PoseStack(), submitNodeCollector);
   }
   //?} else if >= 26.2 {
   /*@Inject(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isOnFire()Z"))
   private void buildcraft$renderBcFluidOverlay(
      CallbackInfo ci, @Local PoseStack poseStack, @Local(argsOnly = true) SubmitNodeCollector submitNodeCollector
   ) {
      FluidWorldRenderer.renderSubmergedOverlay(this.minecraft, poseStack, submitNodeCollector);
   }
   *///?} else {
   /*@Inject(method = "renderScreenEffect", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isOnFire()Z"))
   private void buildcraft$renderBcFluidOverlay(
      CallbackInfo ci, @Local PoseStack poseStack, @Local(argsOnly = true) SubmitNodeCollector submitNodeCollector
   ) {
      FluidWorldRenderer.renderSubmergedOverlay(this.minecraft, poseStack, submitNodeCollector);
   }
   *///?}
}
