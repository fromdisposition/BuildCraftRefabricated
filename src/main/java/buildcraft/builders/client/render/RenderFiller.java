/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.builders.client.render;

import buildcraft.builders.tile.TileFiller;
import buildcraft.lib.client.render.GeometrySink;
import buildcraft.lib.client.render.tile.BcBlockEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.state.level.CameraRenderState;

public class RenderFiller extends BcBlockEntityRenderer<TileFiller, FillerRenderState> {
   public RenderFiller(Context context) {
   }

   @Override
   public FillerRenderState createRenderState() {
      return new FillerRenderState();
   }

   @Override
   protected void extract(TileFiller tile, FillerRenderState state, float partialTick) {
      BuildersRenderGeometry.extractFiller(tile, state);
   }

   @Override
   public void submit(FillerRenderState renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
      BuildersRenderGeometry.renderFillerLeds(renderState, poseStack, GeometrySink.collector(collector));
   }
}
