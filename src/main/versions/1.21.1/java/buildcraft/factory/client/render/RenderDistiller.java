/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.factory.client.render;

import buildcraft.factory.tile.TileDistiller;
import buildcraft.lib.client.render.GeometrySink;
import buildcraft.lib.misc.SpriteUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/** Immediate-mode adapter: same extraction and geometry as the main renderer, see {@link FactoryRenderGeometry}. */
public class RenderDistiller implements BlockEntityRenderer<TileDistiller> {
   private final TextureAtlasSprite[] powerSprites = new TextureAtlasSprite[FactoryRenderGeometry.DISTILLER_POWER_TEXTURES.length];
   private final DistillerRenderState state = new DistillerRenderState();

   public RenderDistiller(BlockEntityRendererProvider.Context context) {
      for (int i = 0; i < this.powerSprites.length; i++) {
         this.powerSprites[i] = SpriteUtil.getSprite(FactoryRenderGeometry.DISTILLER_POWER_TEXTURES[i]);
      }
   }

   @Override
   public void render(TileDistiller tile, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
      FactoryRenderGeometry.extractDistiller(tile, this.state, partialTick);
      FactoryRenderGeometry.renderDistiller(this.state, this.powerSprites, poseStack, GeometrySink.of(buffers), light);
   }
}
