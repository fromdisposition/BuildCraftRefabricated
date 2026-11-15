/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.transport.client.render;

import buildcraft.api.transport.pipe.IPipeBehaviourRenderer;
import buildcraft.api.transport.pipe.PipeBehaviour;
import buildcraft.api.transport.pluggable.PipePluggable;
import buildcraft.lib.client.fluid.BcFluidAppearance;
import buildcraft.lib.client.fluid.BcFluidAppearanceCache;
import buildcraft.lib.client.render.BCLibRenderTypes;
import buildcraft.transport.client.PipeRegistryClient;
import buildcraft.transport.client.model.ModelPipe;
import buildcraft.transport.pipe.Pipe;
import buildcraft.transport.pipe.flow.PipeFlowFluids;
import buildcraft.transport.pipe.flow.PipeFlowItems;
import buildcraft.transport.tile.TilePipeHolder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Draws immediately into a MultiBufferSource; the 1.21.5 render-state + submit pipeline
 * (extractRenderState/submit, SubmitNodeCollector, ItemStackRenderState) is unavailable here.
 */
public class RenderPipeHolder implements BlockEntityRenderer<TilePipeHolder> {

   /** Reused per item for the stacked-item jitter — render() runs single-threaded on the render thread. */
   private static final ThreadLocal<Random> MODEL_OFFSET_RANDOM = ThreadLocal.withInitial(() -> new Random(0L));
   private final int[] itemIndexScratch = new int[1];
   private final double[] itemPosScratch = new double[3];

   public RenderPipeHolder(BlockEntityRendererProvider.Context context) {
   }

   @Override
   public boolean shouldRender(TilePipeHolder pipe, Vec3 cameraPosition) {
      return PipeHolderRenderUtil.hasDynamicContent(pipe) && BlockEntityRenderer.super.shouldRender(pipe, cameraPosition);
   }

   @Override
   public void render(TilePipeHolder pipe, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
      Level level = pipe.getLevel();
      if (level == null) {
         return;
      }
      poseStack.pushPose();

      Pose cutoutPose = poseStack.last();
      VertexConsumer cutout = buffers.getBuffer(BCLibRenderTypes.cutoutBlockSheet());
      ModelPipe.renderCutoutPluggables(pipe, cutoutPose, cutout, light);
      PipeWireRenderer.renderWires(pipe, cutoutPose, light, cutout);

      // Drawn on the depth-sorted translucent block sheet so glass occludes correctly.
      VertexConsumer translucentPluggables = buffers.getBuffer(BCLibRenderTypes.translucentBlockSheet());
      ModelPipe.renderTranslucentPluggables(pipe, cutoutPose, translucentPluggables, light);

      renderItems(pipe, partialTick, poseStack, buffers, light, level);

      renderContents(pipe, partialTick, poseStack, buffers, light);

      poseStack.popPose();
   }

   private void renderItems(TilePipeHolder pipe, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, Level level) {
      Pipe p = pipe.getPipe();
      if (p == null || !(p.flow instanceof PipeFlowItems flowItems)) {
         return;
      }
      long now = level.getGameTime();
      int posHash = (int) pipe.getBlockPos().asLong();
      int[] idx = this.itemIndexScratch;
      idx[0] = 0;
      double[] posScratch = this.itemPosScratch;
      flowItems.forEachItemForRender(item -> {
         int i = idx[0]++;
         ItemStack stack = item.getStack();
         if (stack == null || stack.isEmpty()) {
            return;
         }
         item.writeRenderPosition(BlockPos.ZERO, now, partialTick, flowItems, posScratch);
         Direction dir = item.getRenderDirection(now, partialTick);
         int count = item.stackSize > 0 ? item.stackSize : stack.getCount();
         int models = count > 1 ? 2 : 1;
         Random offset = MODEL_OFFSET_RANDOM.get();
         offset.setSeed(count & 2147483647L);
         for (int m = 0; m < models; m++) {
            poseStack.pushPose();
            float dx = 0.0F;
            float dy = 0.0F;
            float dz = 0.0F;
            if (m > 0) {
               dx = (offset.nextFloat() * 2.0F - 1.0F) * 0.08F;
               dy = (offset.nextFloat() * 2.0F - 1.0F) * 0.08F;
               dz = (offset.nextFloat() * 2.0F - 1.0F) * 0.08F;
            }
            poseStack.translate(posScratch[0] + dx, posScratch[1] + dy, posScratch[2] + dz);
            poseStack.scale(0.3F, 0.3F, 0.3F);
            PipeHolderRenderUtil.applyDirectionRotation(poseStack, dir != null ? dir : Direction.EAST);
            Minecraft.getInstance()
               .getItemRenderer()
               .renderStatic(stack, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, poseStack, buffers, level, posHash + i);
            poseStack.popPose();
         }
         if (item.colour != null) {
            poseStack.pushPose();
            poseStack.translate(posScratch[0], posScratch[1], posScratch[2]);
            VertexConsumer cb = buffers.getBuffer(BCLibRenderTypes.cutoutBlockSheet());
            PipeHolderRenderUtil.renderColourOverlayQuads(poseStack.last(), cb, item.colour, light);
            poseStack.popPose();
         }
      });
   }

   private static void renderContents(TilePipeHolder pipe, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light) {
      Pipe p = pipe.getPipe();
      if (p == null) {
         return;
      }
      PipeRenderContext.setPackedLight(light);
      IPipeBehaviourRenderer<PipeBehaviour> behaviourRenderer = p.behaviour != null ? PipeRegistryClient.getBehaviourRenderer(p.behaviour) : null;
      if (behaviourRenderer != null || PipeHolderRenderUtil.hasDynamicPlugs(pipe)) {
         VertexConsumer buffer = buffers.getBuffer(BCLibRenderTypes.cutoutBlockSheet());
         if (behaviourRenderer != null) {
            behaviourRenderer.render(p.behaviour, 0.0, 0.0, 0.0, partialTicks, buffer, poseStack.last());
         }
         for (Direction facing : PipeHolderRenderUtil.FACES) {
            PipePluggable plug = pipe.getPluggable(facing);
            if (plug != null) {
               PipeHolderRenderUtil.renderPluggable(plug, 0.0, 0.0, 0.0, partialTicks, buffer, poseStack);
            }
         }
      }

      if (p.flow != null && !(p.flow instanceof PipeFlowItems) && PipeRegistryClient.getFlowRenderer(p.flow) != null) {
         RenderType flowType = BCLibRenderTypes.cutoutBlockSheet();
         if (p.flow instanceof PipeFlowFluids fluids) {
            PipeFlowRendererFluids.prepareRenderCache(fluids);
            BcFluidAppearance appearance = fluids.renderCacheAppearance;
            if (appearance != null) {
               flowType = BcFluidAppearanceCache.renderType(appearance);
            }
         }
         VertexConsumer buffer = buffers.getBuffer(flowType);
         PipeHolderRenderUtil.renderFlow(p.flow, 0.0, 0.0, 0.0, partialTicks, buffer, poseStack.last());
      }
   }
}
