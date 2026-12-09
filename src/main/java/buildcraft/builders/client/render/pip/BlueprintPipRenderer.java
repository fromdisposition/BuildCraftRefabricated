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
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
//? if >= 26.2 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
//?} else {
/*import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
*///?}
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryStack;

public class BlueprintPipRenderer extends PictureInPictureRenderer<BlueprintPipRenderState> {
   private static final float PITCH_DEG = 20.0F;
   private static final int YAW_PERIOD_TICKS = 72;
   private static final Vector3f LIGHT0_MODEL_SPACE = new Vector3f(1.0F, 1.0F, 1.0F).normalize();
   private static final Vector3f LIGHT1_MODEL_SPACE = new Vector3f(-1.0F, 1.0F, -1.0F).normalize();
   private GpuBuffer lightingBuffer;
   private int lightingBufferPaddedSize;

   //? if >= 26.2 {
   public BlueprintPipRenderer() {
      super();
   }
   //?} else {
   /*public BlueprintPipRenderer(BufferSource bufferSource) {
      super(bufferSource);
   }
   *///?}

   //? if >= 26.2 {
   @Override
   protected void renderToTexture(BlueprintPipRenderState renderState, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
      SubmitNodeStorage storage = (SubmitNodeStorage) submitNodeCollector;
      //? if < 26.3 {
      /*this.render(renderState, poseStack, GeometrySink.of(storage), () -> Minecraft.getInstance().gameRenderer.featureRenderDispatcher().renderAllFeatures(storage));
      *///?} else {
      this.render(renderState, poseStack, GeometrySink.of(storage), () -> {});
      //?}
   }
   //?} else {
   /*@Override
   protected void renderToTexture(BlueprintPipRenderState renderState, PoseStack poseStack) {
      this.render(renderState, poseStack, GeometrySink.of(this.bufferSource), () -> {
         Minecraft.getInstance().gameRenderer.getFeatureRenderDispatcher().renderAllFeatures();
         this.bufferSource.endBatch();
      });
   }
   *///?}

   private void render(BlueprintPipRenderState renderState, PoseStack poseStack, GeometrySink sink, Runnable flush) {
      Snapshot snapshot = renderState.snapshot();
      BlockPos size = snapshot.size;
      int sizeX = Math.max(1, size.getX());
      int sizeY = Math.max(1, size.getY());
      int sizeZ = Math.max(1, size.getZ());
      poseStack.scale(1.0F, -1.0F, -1.0F);
      Minecraft mc = Minecraft.getInstance();
      long gameTime = mc.level != null ? mc.level.getGameTime() : 0L;
      float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      float yaw = ((float)(gameTime % YAW_PERIOD_TICKS) + partialTick) / (float) YAW_PERIOD_TICKS * 360.0F;
      poseStack.rotate(Axis.XP.rotationDegrees(PITCH_DEG));
      poseStack.rotate(Axis.YP.rotationDegrees(yaw));
      poseStack.translate(-sizeX / 2.0F, -sizeY / 2.0F, -sizeZ / 2.0F);
      Vector3f light0Camera = poseStack.last().transformNormal(LIGHT0_MODEL_SPACE.x(), LIGHT0_MODEL_SPACE.y(), LIGHT0_MODEL_SPACE.z(), new Vector3f());
      Vector3f light1Camera = poseStack.last().transformNormal(LIGHT1_MODEL_SPACE.x(), LIGHT1_MODEL_SPACE.y(), LIGHT1_MODEL_SPACE.z(), new Vector3f());
      this.ensureLightingBufferAllocated();
      this.writeLightDirections(light0Camera, light1Camera);
      GpuBufferSlice savedShaderLights = RenderSystem.getShaderLights();
      RenderSystem.setShaderLights(this.lightingBuffer.slice(0,  Lighting.UBO_SIZE));
      BlueprintPreview.PreviewPlan plan = BlueprintPreview.planFor(snapshot, BlueprintPipRenderer::buildBlockQuads);

      for (BlueprintPreview.TemplateEntry entry : plan.templateEntries) {
         BlueprintPreview.submitTemplateGhostCube(poseStack, entry, sink);
      }

      for (BlueprintPreview.PipeEntry entry : plan.pipeEntries) {
         BlueprintPreview.submitPipeEntry(poseStack, entry, sink);
      }

      for (BlueprintPreview.FluidEntry entry : plan.fluidEntries) {
         BlueprintPreview.submitFluid(poseStack, entry, BlueprintPreview.FULL_BRIGHT, sink, false);
      }

      if (!plan.blockEntries.isEmpty()) {
         sink.submit(poseStack, BCLibRenderTypes.cutoutBlockSheet(), (pose, vc) -> BlueprintPreview.renderBlockEntries(plan.blockEntries, pose, vc));
      }

      flush.run();
      RenderSystem.setShaderLights(savedShaderLights);
   }

   public static void onModelBake() {
      BlueprintPreview.clearPlanCache();
   }

   @Override
   public void close() {
      super.close();
      if (this.lightingBuffer != null) {
         this.lightingBuffer.close();
         this.lightingBuffer = null;
      }
   }

   private void ensureLightingBufferAllocated() {
      if (this.lightingBuffer == null) {
         GpuDevice device = RenderSystem.getDevice();
         //? if >= 26.2 {
         this.lightingBufferPaddedSize = Lighting.UBO_SIZE;
         //?} else {
         /*this.lightingBufferPaddedSize = Mth.roundToward(Lighting.UBO_SIZE, device.getUniformOffsetAlignment());
         *///?}
         this.lightingBuffer = device.createBuffer(() -> "BCBlueprintPipLighting", 136, this.lightingBufferPaddedSize);
      }
   }

   private void writeLightDirections(Vector3f light0, Vector3f light1) {
      MemoryStack stack = MemoryStack.stackPush();

      try {
         ByteBuffer bb = Std140Builder.onStack(stack, Lighting.UBO_SIZE).putVec3(light0).putVec3(light1).get();
         // GpuBuffer.slice length arg is int on 1.21.10 and long on 1.21.11; the (int) cast satisfies both.
         RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.lightingBuffer.slice(0,  this.lightingBufferPaddedSize), bb);
      } catch (Throwable var7) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }
         }

         throw var7;
      }

      if (stack != null) {
         stack.close();
      }
   }

   @Override
   public Class<BlueprintPipRenderState> getRenderStateClass() {
      return BlueprintPipRenderState.class;
   }

   @Override
   protected String getTextureLabel() {
      return "buildcraft_blueprint_preview";
   }

   @Override
   protected float getTranslateY(int height, int guiScale) {
      return height / 2.0F;
   }

   private static final List<MutableQuad> NO_QUADS = List.of();
   private static final net.minecraft.util.RandomSource QUAD_RANDOM = net.minecraft.util.RandomSource.create(42L);

   private static List<MutableQuad> buildBlockQuads(BlockState state) {
      Minecraft mc = Minecraft.getInstance();
      //? if >= 26.1 {
      BlockStateModel model = mc.getModelManager().getBlockStateModelSet().get(state);
      //?} else {
      /*BlockStateModel model = mc.getBlockRenderer().getBlockModelShaper().getBlockModel(state);
      *///?}
      List<BlockStateModelPart> parts = new ArrayList<>();
      if (model == null) {
         return NO_QUADS;
      }

      model.collectParts(QUAD_RANDOM, parts);
      List<BakedQuad> baked = new ArrayList<>();

      for (BlockStateModelPart part : parts) {
         baked.addAll(part.getQuads(null));

         for (Direction face : Direction.values()) {
            baked.addAll(part.getQuads(face));
         }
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
            //? if >= 26.1 {
            net.minecraft.client.color.block.BlockTintSource source = mc.getBlockColors().getTintSource(state, tintIndex);
            int rgb = source == null ? -1 : source.color(state);
            //?} else {
            /*int rgb = mc.getBlockColors().getColor(state, null, null, tintIndex);
            *///?}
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
