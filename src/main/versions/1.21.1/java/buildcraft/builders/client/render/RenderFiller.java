/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.builders.client.render;

import buildcraft.builders.tile.TileFiller;
import buildcraft.lib.client.render.GeometrySink;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class RenderFiller implements BlockEntityRenderer<TileFiller> {
   private final FillerRenderState state = new FillerRenderState();

   public RenderFiller(BlockEntityRendererProvider.Context context) {
   }

   @Override
   public void render(TileFiller tile, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
      BuildersRenderGeometry.extractFiller(tile, this.state);
      BuildersRenderGeometry.renderFillerLeds(this.state, poseStack, GeometrySink.of(buffers));
   }
}
