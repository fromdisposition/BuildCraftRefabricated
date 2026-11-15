/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.factory.client.render;

import buildcraft.factory.tile.TileTank;
import buildcraft.lib.client.render.GeometrySink;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import buildcraft.lib.nbt.BcProfiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class RenderTank implements BlockEntityRenderer<TileTank, TankRenderState> {
   public RenderTank(Context context) {
   }

   @Override
   public TankRenderState createRenderState() {
      return new TankRenderState();
   }

   @Override
   public void extractRenderState(TileTank tile, TankRenderState state, float partialTick, Vec3 cameraPos, @Nullable CrumblingOverlay crumblingOverlay) {
      BlockEntityRenderer.super.extractRenderState(tile, state, partialTick, cameraPos, crumblingOverlay);
      FactoryRenderGeometry.extractTank(tile, state, partialTick);
   }

   @Override
   public void submit(TankRenderState renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
      ProfilerFiller _profiler = BcProfiler.get();
      _profiler.push("buildcraft:tank_submit");

      try {
         FactoryRenderGeometry.renderTank(renderState, poseStack, GeometrySink.collector(collector), renderState.lightCoords);
      } finally {
         _profiler.pop();
      }
   }
}
