package buildcraft.energy.platform;

import buildcraft.energy.BCEnergyBlockEntities;
import buildcraft.fabric.BCEnergyFluidsFabric;
import buildcraft.energy.BCEnergyItems;
import buildcraft.energy.BCEnergyMenuTypes;
import buildcraft.energy.BCEnergyModels;
import buildcraft.energy.client.gui.GuiDynamoMJ;
import buildcraft.energy.client.gui.GuiEngineIron_BC8;
import buildcraft.energy.client.gui.GuiEngineRF;
import buildcraft.energy.client.gui.GuiEngineStone_BC8;
import buildcraft.lib.client.BCTooltips;
import buildcraft.lib.client.fluid.BcFluidTintUtil;
import buildcraft.lib.client.model.MutableQuad;
import buildcraft.lib.client.render.tile.RenderEngine_BC8;
import buildcraft.lib.engine.TileEngineBase_BC8;
import java.util.function.BiFunction;
//? if >= 26.1 {
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
//?} else {
/*import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
*///?}
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRenderHandler;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
//? if >= 26.1 {
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.renderer.block.FluidModel.Unbaked;
import net.minecraft.client.resources.model.sprite.Material;
//?}
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class BCEnergyFabricClient {
   private BCEnergyFabricClient() {
   }

   public static void init() {
      for (BCEnergyFluidsFabric.FluidEntry entry : BCEnergyFluidsFabric.ALL) {
         //? if >= 26.1 {
         Material stillMaterial = new Material(BcFluidTintUtil.bakedStillSpriteId(entry.name()));
         Material flowMaterial = new Material(BcFluidTintUtil.bakedFlowSpriteId(entry.name()));
         Material underwaterMaterial = new Material(Identifier.fromNamespaceAndPath("buildcraftenergy", "block/fluids/underwater/" + entry.name()));
         Unbaked model = new Unbaked(stillMaterial, flowMaterial, underwaterMaterial, BlockTintSources.constant(-1));
         //? if >= 26.4 {
         /*// One Fluid per oil on 26.4+, so there is no separate flowing variant to register.
         FluidRenderingRegistry.register(entry.still(), model);
         *///?} else {
         FluidRenderingRegistry.register(entry.still(), entry.flowing(), model);
         //?}
         FluidRenderingRegistry.setBlockTransparency(entry.block(), true);
         //?} else {
         /*// 1.21.x renders fluids via Fabric's FluidRenderHandlerRegistry; BC's pre-baked still/flow
         // sprites are supplied through a SimpleFluidRenderHandler (colour is baked in, so no tint).
         SimpleFluidRenderHandler handler = new SimpleFluidRenderHandler(
            BcFluidTintUtil.bakedStillSpriteId(entry.name()),
            BcFluidTintUtil.bakedFlowSpriteId(entry.name())
         );
         FluidRenderHandlerRegistry.INSTANCE.register(entry.still(), entry.flowing(), handler);
         FluidRenderHandlerRegistry.INSTANCE.setBlockTransparency(entry.block(), true);
         *///?}
         FluidVariantRenderHandler whiteTint = new FluidVariantRenderHandler() {
            @Override
            public int getColor(FluidVariant variant, BlockAndTintGetter level, BlockPos pos) {
               return -1;
            }
         };
         FluidVariantRendering.register(entry.still(), whiteTint);
         if (entry.flowing() != entry.still()) {
            FluidVariantRendering.register(entry.flowing(), whiteTint);
         }
      }

      MenuScreens.register(BCEnergyMenuTypes.ENGINE_STONE, GuiEngineStone_BC8::new);
      MenuScreens.register(BCEnergyMenuTypes.ENGINE_IRON, GuiEngineIron_BC8::new);
      if (BCEnergyMenuTypes.ENGINE_FE != null) {
         MenuScreens.register(BCEnergyMenuTypes.ENGINE_FE, GuiEngineRF::new);
      }

      if (BCEnergyMenuTypes.DYNAMO_MJ != null) {
         MenuScreens.register(BCEnergyMenuTypes.DYNAMO_MJ, GuiDynamoMJ::new);
      }

      registerEngineBer(BCEnergyBlockEntities.ENGINE_STONE, BCEnergyModels::getStoneEngineQuads);
      registerEngineBer(BCEnergyBlockEntities.ENGINE_IRON, BCEnergyModels::getIronEngineQuads);
      if (BCEnergyBlockEntities.ENGINE_FE != null) {
         registerEngineBer(BCEnergyBlockEntities.ENGINE_FE, BCEnergyModels::getFeEngineQuads);
      }

      if (BCEnergyBlockEntities.DYNAMO_MJ != null) {
         registerEngineBer(BCEnergyBlockEntities.DYNAMO_MJ, BCEnergyModels::getDynamoQuads);
      }

      BCTooltips.addTooltip(BCEnergyItems.ENGINE_STONE, "tip.block.engine_stone");
      BCTooltips.addTooltip(BCEnergyItems.ENGINE_IRON, "tip.block.engine_iron");
      if (BCEnergyItems.ENGINE_FE != null) {
         BCTooltips.addTooltip(BCEnergyItems.ENGINE_FE, "tip.block.engine_rf");
      }

      if (BCEnergyItems.DYNAMO_MJ != null) {
         BCTooltips.addTooltip(BCEnergyItems.DYNAMO_MJ, "tip.block.mj_dynamo");
      }
   }

   @SuppressWarnings("unchecked")
   private static <T extends TileEngineBase_BC8> void registerEngineBer(BlockEntityType<T> type, BiFunction<T, Float, MutableQuad[]> quads) {
      BlockEntityRenderers.register(type, ctx -> new RenderEngine_BC8((engine, pt) -> quads.apply((T)engine, pt)));
   }
}
