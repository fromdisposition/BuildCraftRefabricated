/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.factory.client.render;

import buildcraft.factory.tile.TileHeatExchange;
import buildcraft.lib.client.render.GeometrySink;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Immediate-mode adapter: same extraction and geometry as the main renderer, see {@link FactoryRenderGeometry}. */
public class RenderHeatExchange implements BlockEntityRenderer<TileHeatExchange> {
   private final HeatExchangeRenderState state = new HeatExchangeRenderState();

   public RenderHeatExchange(BlockEntityRendererProvider.Context context) {
   }

   @Override
   public boolean shouldRenderOffScreen(TileHeatExchange tile) {
      return tile.isStart();
   }

   @Override
   public void render(TileHeatExchange tile, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
      FactoryRenderGeometry.extractHeatExchange(tile, this.state, partialTick);
      FactoryRenderGeometry.renderHeatExchange(this.state, poseStack, GeometrySink.of(buffers), light);
   }
}
