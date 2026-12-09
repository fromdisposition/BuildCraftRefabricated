/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.builders.client.render.pip;

import buildcraft.builders.snapshot.Snapshot;
import buildcraft.lib.client.model.MutableQuad;
import buildcraft.lib.client.render.BCLibRenderTypes;
import buildcraft.lib.client.render.GeometrySink;
import buildcraft.lib.gui.BCGraphics;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.RandomSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** No PictureInPictureRenderer on this version; draws the rotating 3D preview directly in the GUI pose space via the classic BakedModel.getQuads API. */
public final class BlueprintPipRenderer {
   private BlueprintPipRenderer() {
   }

   public static void render(BCGraphics g, Snapshot snapshot, int x0, int y0, int x1, int y1, float scale) {
      if (snapshot == null) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      BlockPos size = snapshot.size;
      int sizeX = Math.max(1, size.getX());
      int sizeY = Math.max(1, size.getY());
      int sizeZ = Math.max(1, size.getZ());
      long gameTime = mc.level != null ? mc.level.getGameTime() : 0L;
      float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      float yaw = ((float) (gameTime % 72L) + partialTick) / 72.0F * 360.0F;

      BlueprintPreview.PreviewPlan plan = BlueprintPreview.planFor(snapshot, BlueprintPipRenderer::buildBlockQuads);
      MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
      GeometrySink sink = GeometrySink.of(buffers);

      g.raw.flush();
      g.raw.enableScissor(x0, y0, x1, y1);
      RenderSystem.enableDepthTest();

      PoseStack poseStack = g.raw.pose();
      poseStack.pushPose();
      poseStack.translate((x0 + x1) / 2.0F, (y0 + y1) / 2.0F, 250.0F);
      poseStack.scale(scale, scale, scale);
      // Flip Y only (GUI y-down vs model y-up); also flipping Z, as the offscreen PiP path does, cancels the
      // reflection and culls outward faces / inverts depth, since this renders straight to the GUI, not a texture.
      poseStack.scale(1.0F, -1.0F, 1.0F);
      poseStack.rotate(Axis.XP.rotationDegrees(20.0F));
      poseStack.rotate(Axis.YP.rotationDegrees(yaw));
      poseStack.translate(-sizeX / 2.0F, -sizeY / 2.0F, -sizeZ / 2.0F);

      for (BlueprintPreview.TemplateEntry entry : plan.templateEntries) {
         BlueprintPreview.submitTemplateGhostCube(poseStack, entry, sink);
      }

      for (BlueprintPreview.PipeEntry entry : plan.pipeEntries) {
         BlueprintPreview.submitPipeEntry(poseStack, entry, sink);
      }

      if (!plan.blockEntries.isEmpty()) {
         sink.submit(poseStack, BCLibRenderTypes.cutoutBlockSheet(), (pose, vc) -> BlueprintPreview.renderBlockEntries(plan.blockEntries, pose, vc));
      }

      for (BlueprintPreview.FluidEntry entry : plan.fluidEntries) {
         BlueprintPreview.submitFluid(poseStack, entry, BlueprintPreview.FULL_BRIGHT, sink, true);
      }

      buffers.endBatch();
      poseStack.popPose();
      g.raw.disableScissor();
   }

   private static final List<MutableQuad> NO_QUADS = List.of();
   private static final RandomSource QUAD_RANDOM = RandomSource.create(42L);

   private static List<MutableQuad> buildBlockQuads(BlockState state) {
      Minecraft mc = Minecraft.getInstance();
      BakedModel model = mc.getBlockRenderer().getBlockModelShaper().getBlockModel(state);
      if (model == null) {
         return NO_QUADS;
      }

      List<BakedQuad> baked = new ArrayList<>(model.getQuads(state, null, QUAD_RANDOM));

      for (Direction face : Direction.values()) {
         baked.addAll(model.getQuads(state, face, QUAD_RANDOM));
      }

      if (baked.isEmpty()) {
         return NO_QUADS;
      }

      List<MutableQuad> quads = new ArrayList<>(baked.size());

      for (BakedQuad quad : baked) {
         MutableQuad mutable = new MutableQuad().fromBakedBlock(quad);
         mutable.setCalculatedDiffuse();
         int tintIndex = mutable.getTint();
         if (tintIndex >= 0) {
            int rgb = mc.getBlockColors().getColor(state, null, null, tintIndex);
            if (rgb != -1) {
               mutable.multColouri(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, 255);
            }
         }

         mutable.lighti(15, 15);
         quads.add(mutable);
      }

      return quads;
   }
}
