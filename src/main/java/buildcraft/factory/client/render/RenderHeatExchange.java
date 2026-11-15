/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.factory.client.render;

import buildcraft.factory.tile.TileHeatExchange;
import buildcraft.lib.client.render.GeometrySink;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class RenderHeatExchange implements BlockEntityRenderer<TileHeatExchange, HeatExchangeRenderState> {
   public RenderHeatExchange(Context context) {
   }

   @Override
   public HeatExchangeRenderState createRenderState() {
      return new HeatExchangeRenderState();
   }

   @Override
   public void extractRenderState(TileHeatExchange tile, HeatExchangeRenderState state, float partialTick, Vec3 cameraPos, @Nullable CrumblingOverlay crumblingOverlay) {
      BlockEntityRenderer.super.extractRenderState(tile, state, partialTick, cameraPos, crumblingOverlay);
      FactoryRenderGeometry.extractHeatExchange(tile, state, partialTick);
   }

   @Override
   public void submit(HeatExchangeRenderState renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
      FactoryRenderGeometry.renderHeatExchange(renderState, poseStack, GeometrySink.collector(collector), renderState.lightCoords);
   }

   @Override
   public boolean shouldRender(TileHeatExchange blockEntity, Vec3 cameraPos) {
      return blockEntity.isStart();
   }
}
