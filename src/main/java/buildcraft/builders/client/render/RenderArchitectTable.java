/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.builders.client.render;

import buildcraft.builders.tile.TileArchitectTable;
import buildcraft.lib.client.render.GeometrySink;
import buildcraft.lib.client.render.tile.BcBlockEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.state.level.CameraRenderState;

public class RenderArchitectTable extends BcBlockEntityRenderer<TileArchitectTable, ArchitectTableRenderState> {
   public RenderArchitectTable(Context context) {
   }

   @Override
   public ArchitectTableRenderState createRenderState() {
      return new ArchitectTableRenderState();
   }

   @Override
   protected void extract(TileArchitectTable tile, ArchitectTableRenderState state, float partialTick) {
      BuildersRenderGeometry.extractArchitectTable(tile, state);
   }

   @Override
   public void submit(ArchitectTableRenderState renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
      BuildersRenderGeometry.renderArchitectTableLeds(renderState, poseStack, GeometrySink.collector(collector));
   }
}
