/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.builders.client.render;

import buildcraft.builders.tile.TileQuarry;
import buildcraft.lib.client.render.GeometrySink;
import buildcraft.lib.client.render.tile.BcBlockEntityRenderer;
//? if < 26.1 {
/*import buildcraft.lib.client.render.laser.LaserBatch;
import net.minecraft.world.phys.Vec3;
*///?}
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.state.level.CameraRenderState;

public class RenderQuarry extends BcBlockEntityRenderer<TileQuarry, QuarryRenderState> {
   public RenderQuarry(Context context) {
   }

   @Override
   public QuarryRenderState createRenderState() {
      return new QuarryRenderState();
   }

   @Override
   protected void extract(TileQuarry tile, QuarryRenderState state, float partialTick) {
      BuildersRenderGeometry.extractQuarry(tile, state);
   }

   @Override
   public void submit(QuarryRenderState renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
      BuildersRenderGeometry.renderQuarryLeds(renderState, poseStack, GeometrySink.collector(collector));

      //? if < 26.1 {
      /*// 1.21.10/1.21.11: the world-render path (BCBuildersWorldRenderer.renderAllQuarries) draws the frame/drill
      // via WorldRenderEvents AFTER translucent water, cutting the underwater drill from above. The block-entity
      // submit pass runs BEFORE translucent water, so draw the frame/drill here instead (immediate LaserBatch on
      // < 26.2), exactly like the LEDs above and the 1.21.1 immediate BER. cameraPos = this quarry's BlockPos makes
      // renderQuarry's absolute world coords block-relative, matching this BER's pose (translated to blockPos - cam).
      if (renderState.tile != null) {
         LaserBatch.begin();
         BCBuildersWorldRenderer.renderQuarry(
            renderState.tile, poseStack, Vec3.atLowerCornerOf(renderState.tile.getBlockPos()), renderState.partialTick
         );
         LaserBatch.end();
      }
      *///?}
   }

   //? if < 26.1 {
   /*// The frame/drill drawn in submit() extends far beyond the quarry block, so (like a beacon beam) the BER must
   // not be frustum-culled when the block leaves the view, and its view distance must be large enough that a big
   // quarry still renders when the camera is near the frame but far from the block. 26.1+ draws the frame/drill via
   // the world renderer (renderAllQuarries), which has no per-BER culling, so this is only needed for the BER path.
   @Override
   public boolean shouldRenderOffScreen() {
      return true;
   }

   @Override
   public int getViewDistance() {
      return 256;
   }
   *///?}
}
