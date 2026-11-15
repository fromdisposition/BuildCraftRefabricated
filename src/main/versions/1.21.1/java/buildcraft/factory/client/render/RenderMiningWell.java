/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.factory.client.render;

import buildcraft.factory.tile.TileMiningWell;
import buildcraft.lib.client.render.GeometrySink;
import buildcraft.lib.misc.SpriteUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public class RenderMiningWell implements BlockEntityRenderer<TileMiningWell> {
   private static final Identifier SHAFT_TEXTURE = Identifier.fromNamespaceAndPath("buildcraftfactory", "block/mining_well/tube");
   private final TextureAtlasSprite shaftSprite;
   private final MiningWellRenderState state = new MiningWellRenderState();

   public RenderMiningWell(BlockEntityRendererProvider.Context context) {
      this.shaftSprite = SpriteUtil.getSprite(SHAFT_TEXTURE);
   }

   @Override
   public void render(TileMiningWell tile, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
      FactoryRenderGeometry.extractMiningWell(tile, this.state, partialTick);
      FactoryRenderGeometry.renderMiningWell(this.state, tile.getBlockPos(), this.shaftSprite, poseStack, GeometrySink.of(buffers));
   }

   @Override
   public boolean shouldRenderOffScreen(TileMiningWell blockEntity) {
      return MinerShaftBer.shouldRenderOffScreen();
   }

   @Override
   public int getViewDistance() {
      return MinerShaftBer.getViewDistance();
   }

   @Override
   public boolean shouldRender(TileMiningWell blockEntity, Vec3 cameraPosition) {
      return MinerShaftBer.shouldRender(blockEntity, cameraPosition);
   }
}
