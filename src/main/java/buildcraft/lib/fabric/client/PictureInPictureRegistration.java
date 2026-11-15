package buildcraft.lib.fabric.client;

import buildcraft.builders.client.render.pip.BlueprintPipRenderer;
import buildcraft.builders.client.render.pip.TooltipBlueprintPipRenderer;
//? if >= 26.1 {
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
//?} else if >= 1.21.10 {
/*import net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry;
*///?}

// Uses Fabric's {@link PictureInPictureRendererRegistry} rather than mixin-appending to GameRenderer's renderer list:
// under NeoForge/Sinytra Connector that vanilla list holds registration objects, not renderers, so injected ones ClassCastException.
public final class PictureInPictureRegistration {
   private PictureInPictureRegistration() {
   }

   public static void register() {
      //? if >= 26.2 {
      PictureInPictureRendererRegistry.register(ctx -> new BlueprintPipRenderer());
      PictureInPictureRendererRegistry.register(ctx -> new TooltipBlueprintPipRenderer());
      //?} else if >= 26.1 {
      /*PictureInPictureRendererRegistry.register(ctx -> new BlueprintPipRenderer(ctx.bufferSource()));
      PictureInPictureRendererRegistry.register(ctx -> new TooltipBlueprintPipRenderer(ctx.bufferSource()));
      *///?} else if >= 1.21.10 {
      /*SpecialGuiElementRegistry.register(ctx -> new BlueprintPipRenderer(ctx.vertexConsumers()));
      SpecialGuiElementRegistry.register(ctx -> new TooltipBlueprintPipRenderer(ctx.vertexConsumers()));
      *///?}
   }
}
