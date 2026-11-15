/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.builders.client.render;

import buildcraft.builders.tile.TileQuarry;
import buildcraft.lib.client.render.GeometrySink;
import buildcraft.lib.client.render.laser.LaserBatch;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.Vec3;

public class RenderQuarry implements BlockEntityRenderer<TileQuarry> {
   private final QuarryRenderState state = new QuarryRenderState();

   public RenderQuarry(BlockEntityRendererProvider.Context context) {
   }

   @Override
   public void render(TileQuarry tile, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
      BuildersRenderGeometry.extractQuarry(tile, this.state);
      BuildersRenderGeometry.renderQuarryLeds(this.state, poseStack, GeometrySink.of(buffers));

      // BE pass runs before the translucent water pass, so the drill lands in the depth buffer first and water blends over it.
      // cameraPos = this tile's BlockPos makes renderQuarry's world coords block-relative, matching this BER's already-translated pose.
      LaserBatch.begin();
      BCBuildersWorldRenderer.renderQuarry(tile, poseStack, Vec3.atLowerCornerOf(tile.getBlockPos()), partialTick);
      LaserBatch.end();
   }

   @Override
   public boolean shouldRenderOffScreen(TileQuarry tile) {
      // The frame/drill extends far beyond the quarry block, so don't frustum-cull the BER on the block alone.
      return true;
   }

   @Override
   public int getViewDistance() {
      // 256 covers a large quarry's frame/drill reach past the default 64-block BER view distance, so it doesn't vanish near the frame.
      return 256;
   }
}
