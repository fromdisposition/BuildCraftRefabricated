/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.factory.client.render;

import buildcraft.factory.tile.TileMiningWell;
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
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class RenderMiningWell implements BlockEntityRenderer<TileMiningWell, MiningWellRenderState> {
   private static final Identifier SHAFT_TEXTURE = Identifier.fromNamespaceAndPath("buildcraftfactory", "block/mining_well/tube");
   private final TextureAtlasSprite shaftSprite;

   public RenderMiningWell(Context context) {
      //? if >= 26.1 {
      this.shaftSprite = context.sprites().get(new SpriteId(BcTextureAtlases.BLOCKS_TEXTURE, SHAFT_TEXTURE));
      //?} else {
      /*this.shaftSprite = context.materials().get(new Material(BcTextureAtlases.BLOCKS_TEXTURE, SHAFT_TEXTURE));
      *///?}
   }

   @Override
   public MiningWellRenderState createRenderState() {
      return new MiningWellRenderState();
   }

   @Override
   public void extractRenderState(TileMiningWell tile, MiningWellRenderState state, float partialTick, Vec3 cameraPos, @Nullable CrumblingOverlay crumblingOverlay) {
      BlockEntityRenderer.super.extractRenderState(tile, state, partialTick, cameraPos, crumblingOverlay);
      FactoryRenderGeometry.extractMiningWell(tile, state, partialTick);
   }

   @Override
   public void submit(MiningWellRenderState renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
      FactoryRenderGeometry.renderMiningWell(renderState, renderState.blockPos, this.shaftSprite, poseStack, GeometrySink.collector(collector));
   }

   @Override
   public boolean shouldRenderOffScreen() {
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
