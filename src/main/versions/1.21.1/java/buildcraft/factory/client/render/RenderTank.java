/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.factory.client.render;

import buildcraft.factory.tile.TileTank;
import buildcraft.lib.client.render.GeometrySink;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class RenderTank implements BlockEntityRenderer<TileTank> {
   private final TankRenderState state = new TankRenderState();

   public RenderTank(BlockEntityRendererProvider.Context context) {
   }

   @Override
   public void render(TileTank tile, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
      FactoryRenderGeometry.extractTank(tile, this.state, partialTick);
      FactoryRenderGeometry.renderTank(this.state, poseStack, GeometrySink.of(buffers), light);
   }
}
