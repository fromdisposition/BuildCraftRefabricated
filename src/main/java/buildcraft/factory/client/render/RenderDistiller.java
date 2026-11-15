/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.factory.client.render;

import buildcraft.factory.tile.TileDistiller;
import buildcraft.lib.client.render.GeometrySink;
import buildcraft.lib.client.texture.BcTextureAtlases;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
//? if >= 26.1 {
import net.minecraft.client.resources.model.sprite.SpriteId;
//?} else {
/*import net.minecraft.client.resources.model.sprite.Material;
*///?}
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class RenderDistiller implements BlockEntityRenderer<TileDistiller, DistillerRenderState> {
   private final TextureAtlasSprite[] powerSprites = new TextureAtlasSprite[FactoryRenderGeometry.DISTILLER_POWER_TEXTURES.length];

   public RenderDistiller(Context context) {
      for (int i = 0; i < this.powerSprites.length; i++) {
         //? if >= 26.1 {
         this.powerSprites[i] = context.sprites().get(new SpriteId(BcTextureAtlases.BLOCKS_TEXTURE, FactoryRenderGeometry.DISTILLER_POWER_TEXTURES[i]));
         //?} else {
         /*this.powerSprites[i] = context.materials().get(new Material(BcTextureAtlases.BLOCKS_TEXTURE, FactoryRenderGeometry.DISTILLER_POWER_TEXTURES[i]));
         *///?}
      }
   }

   @Override
   public DistillerRenderState createRenderState() {
      return new DistillerRenderState();
   }

   @Override
   public void extractRenderState(TileDistiller tile, DistillerRenderState state, float partialTick, Vec3 cameraPos, @Nullable CrumblingOverlay crumblingOverlay) {
      BlockEntityRenderer.super.extractRenderState(tile, state, partialTick, cameraPos, crumblingOverlay);
      FactoryRenderGeometry.extractDistiller(tile, state, partialTick);
   }

   @Override
   public void submit(DistillerRenderState renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
      FactoryRenderGeometry.renderDistiller(renderState, this.powerSprites, poseStack, GeometrySink.collector(collector), renderState.lightCoords);
   }
}
