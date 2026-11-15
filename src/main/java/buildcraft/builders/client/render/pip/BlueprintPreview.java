/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.builders.client.render.pip;

import buildcraft.api.schematics.ISchematicBlock;
import buildcraft.api.transport.pluggable.PluggableModelKey;
import buildcraft.builders.snapshot.Blueprint;
import buildcraft.builders.snapshot.Snapshot;
import buildcraft.builders.snapshot.Template;
import buildcraft.lib.client.fluid.BcFluidAppearance;
import buildcraft.lib.client.fluid.BcFluidAppearanceCache;
import buildcraft.lib.client.fluid.BcFluidVertexEmitter;
import buildcraft.lib.client.model.ModelUtil;
import buildcraft.lib.client.model.MutableQuad;
import buildcraft.lib.client.render.BCLibRenderTypes;
import buildcraft.lib.client.render.GeometrySink;
import buildcraft.lib.fluid.stack.FluidStack;
import buildcraft.transport.client.model.ModelPipe;
import buildcraft.transport.client.model.PipePluggableQuadCache;
import buildcraft.transport.client.model.key.PipeModelKey;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Function;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.joml.Vector3f;

final class BlueprintPreview {
   static final int FULL_BRIGHT = 15728880;
   private static final Identifier SCAN_TEXTURE = Identifier.parse("buildcraftbuilders:textures/block/scan.png");
   private static final int TEMPLATE_GHOST_ALPHA = 128;
   private static final Vector3f GHOST_CENTER = new Vector3f(0.5F, 0.5F, 0.5F);
   private static final Vector3f GHOST_RADIUS = new Vector3f(0.5F, 0.5F, 0.5F);
   private static final ModelUtil.UvFaceData GHOST_UVS = new ModelUtil.UvFaceData(0.0F, 0.0F, 1.0F, 1.0F);
   private static final Map<PlanKey, PreviewPlan> PLAN_CACHE = new LinkedHashMap<PlanKey, PreviewPlan>(16, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<PlanKey, PreviewPlan> eldest) {
         return this.size() > 16;
      }
   };
   private static final ThreadLocal<MutableBlockPos> NEIGHBOR_SCRATCH = ThreadLocal.withInitial(MutableBlockPos::new);

   private BlueprintPreview() {
   }

   static void clearPlanCache() {
      PLAN_CACHE.clear();
   }

   static PreviewPlan planFor(Snapshot snapshot, Function<BlockState, List<MutableQuad>> blockQuads) {
      return PLAN_CACHE.computeIfAbsent(PlanKey.of(snapshot), ignored -> buildPlan(snapshot, blockQuads));
   }

   static void submitTemplateGhostCube(PoseStack poseStack, TemplateEntry entry, GeometrySink sink) {
      poseStack.pushPose();
      poseStack.translate(entry.x, entry.y, entry.z);
      sink.submit(poseStack, BCLibRenderTypes.entityTranslucent(SCAN_TEXTURE), (pose, vc) -> {
         for (Direction face : entry.faces) {
            ModelUtil.createFace(face, GHOST_CENTER, GHOST_RADIUS, GHOST_UVS).lighti(15, 15).colouri(255, 255, 255, TEMPLATE_GHOST_ALPHA).render(pose, vc);
         }
      });
      poseStack.popPose();
   }

   static void submitPipeEntry(PoseStack poseStack, PipeEntry entry, GeometrySink sink) {
      poseStack.pushPose();
      poseStack.translate(entry.x, entry.y, entry.z);
      sink.submit(poseStack, BCLibRenderTypes.cutoutBlockSheet(), (pose, vc) -> {
         ModelPipe.renderDirect(entry.pipeKey, pose, vc, FULL_BRIGHT);
         for (PluggableModelKey key : entry.plugs) {
            PipePluggableQuadCache.renderCutoutTintResolved(key, pose, vc, FULL_BRIGHT, null, null);
         }
      });
      sink.submit(poseStack, BCLibRenderTypes.translucentBlockSheet(), (pose, vc) -> ModelPipe.renderMaskOverlay(entry.pipeKey, pose, vc, FULL_BRIGHT, 76));
      poseStack.popPose();
   }

   static void submitFluid(PoseStack poseStack, FluidEntry entry, int lightmap, GeometrySink sink, boolean topOnly) {
      if (topOnly && entry.cullTop) {
         return;
      }

      FluidState fluidState = entry.fluidState;
      FluidStack stack = new FluidStack(fluidState.getType(), 1);
      BcFluidAppearance appearance = BcFluidAppearanceCache.get(stack);
      if (appearance == null || appearance.sprite() == null) {
         return;
      }

      TextureAtlasSprite sprite = appearance.sprite();
      int tint = appearance.tint();
      float a0 = (tint >>> 24 & 0xFF) / 255.0F;
      float r = (tint >>> 16 & 0xFF) / 255.0F;
      float g = (tint >>> 8 & 0xFF) / 255.0F;
      float b = (tint & 0xFF) / 255.0F;
      float a = a0 <= 0.0F ? 1.0F : a0;
      float h = fluidState.isSource() ? 1.0F : Math.max(0.125F, fluidState.getOwnHeight());
      poseStack.pushPose();
      poseStack.translate(entry.x, entry.y, entry.z);
      sink.submit(poseStack, BcFluidAppearanceCache.renderType(appearance), (pose, vc) -> {
         int overlay = OverlayTexture.NO_OVERLAY;
         float u0 = sprite.getU(0.0F);
         float u1 = sprite.getU(1.0F);
         float v0 = sprite.getV(0.0F);
         float v1 = sprite.getV(1.0F);
         float vh = sprite.getV(1.0F - h);
         if (!entry.cullTop) {
            BcFluidVertexEmitter.emitQuadWithAtlasUv(pose, vc, sprite, 0.0F, h, 0.0F, u0, v0, 0.0F, h, 1.0F, u0, v1, 1.0F, h, 1.0F, u1, v1, 1.0F, h, 0.0F, u1, v0, 0.0F, 1.0F, 0.0F, r, g, b, a, lightmap, overlay);
         }

         if (topOnly) {
            return;
         }

         if (!entry.cullBottom) {
            BcFluidVertexEmitter.emitQuadWithAtlasUv(pose, vc, sprite, 0.0F, 0.0F, 0.0F, u0, v0, 1.0F, 0.0F, 0.0F, u1, v0, 1.0F, 0.0F, 1.0F, u1, v1, 0.0F, 0.0F, 1.0F, u0, v1, 0.0F, -1.0F, 0.0F, r, g, b, a, lightmap, overlay);
         }

         if (!entry.cullNorth) {
            BcFluidVertexEmitter.emitQuadWithAtlasUv(pose, vc, sprite, 0.0F, 0.0F, 0.0F, u0, v1, 0.0F, h, 0.0F, u0, vh, 1.0F, h, 0.0F, u1, vh, 1.0F, 0.0F, 0.0F, u1, v1, 0.0F, 0.0F, -1.0F, r, g, b, a, lightmap, overlay);
         }

         if (!entry.cullSouth) {
            BcFluidVertexEmitter.emitQuadWithAtlasUv(pose, vc, sprite, 1.0F, 0.0F, 1.0F, u0, v1, 1.0F, h, 1.0F, u0, vh, 0.0F, h, 1.0F, u1, vh, 0.0F, 0.0F, 1.0F, u1, v1, 0.0F, 0.0F, 1.0F, r, g, b, a, lightmap, overlay);
         }

         if (!entry.cullWest) {
            BcFluidVertexEmitter.emitQuadWithAtlasUv(pose, vc, sprite, 0.0F, 0.0F, 1.0F, u0, v1, 0.0F, h, 1.0F, u0, vh, 0.0F, h, 0.0F, u1, vh, 0.0F, 0.0F, 0.0F, u1, v1, -1.0F, 0.0F, 0.0F, r, g, b, a, lightmap, overlay);
         }

         if (!entry.cullEast) {
            BcFluidVertexEmitter.emitQuadWithAtlasUv(pose, vc, sprite, 1.0F, 0.0F, 0.0F, u0, v1, 1.0F, h, 0.0F, u0, vh, 1.0F, h, 1.0F, u1, vh, 1.0F, 0.0F, 1.0F, u1, v1, 1.0F, 0.0F, 0.0F, r, g, b, a, lightmap, overlay);
         }
      });
      poseStack.popPose();
   }

   static void renderBlockEntries(List<BlockEntry> entries, Pose pose, VertexConsumer vc) {
      MutableQuad scratch = new MutableQuad();

      for (BlockEntry entry : entries) {
         for (MutableQuad quad : entry.quads) {
            scratch.copyFrom(quad);
            scratch.translatef(entry.x, entry.y, entry.z);
            scratch.render(pose, vc);
         }
      }
   }

   private static PreviewPlan buildPlan(Snapshot snapshot, Function<BlockState, List<MutableQuad>> blockQuads) {
      PreviewPlan plan = new PreviewPlan();
      BlockPos size = snapshot.size;
      int sizeX = Math.max(1, size.getX());
      int sizeY = Math.max(1, size.getY());
      int sizeZ = Math.max(1, size.getZ());
      Blueprint blueprint = snapshot instanceof Blueprint bp ? bp : null;
      Template template = snapshot instanceof Template tp ? tp : null;
      Map<BlockState, List<MutableQuad>> stateCache = new HashMap<>();
      MutableBlockPos pos = new MutableBlockPos();

      for (int z = 0; z < sizeZ; z++) {
         for (int y = 0; y < sizeY; y++) {
            for (int x = 0; x < sizeX; x++) {
               pos.set(x, y, z);
               int dataIndex = Snapshot.posToIndex(size, pos);
               if (template != null) {
                  if (template.data != null && template.data.get(dataIndex)) {
                     EnumSet<Direction> faces = TemplateGhostGeometry.visibleFaces(template, size, x, y, z);
                     if (!faces.isEmpty()) {
                        plan.templateEntries.add(new TemplateEntry(x, y, z, faces));
                     }
                  }
               } else if (blueprint != null && blueprint.data != null) {
                  int index = blueprint.data[dataIndex];
                  if (index >= 0 && index < blueprint.palette.size()) {
                     ISchematicBlock schBlock = blueprint.palette.get(index);
                     if (schBlock != null && !schBlock.isAir()) {
                        BlockState state = schBlock.getBlockStateForRender();
                        if (state != null && !state.isAir()) {
                           if (PipePreviewModel.isPipe(state)) {
                              PipeModelKey pipeKey = PipePreviewModel.modelKey(schBlock.getTileNbtForRender());
                              if (pipeKey != null) {
                                 plan.pipeEntries.add(new PipeEntry(
                                    x, y, z, withBlueprintConnections(pipeKey, blueprint, size, x, y, z), PipePreviewModel.pluggableKeys(schBlock.getTileNbtForRender())
                                 ));
                                 continue;
                              }
                           }

                           FluidState fluidState = state.getFluidState();
                           if (!fluidState.isEmpty()) {
                              Fluid fluid = fluidState.getType();
                              plan.fluidEntries.add(new FluidEntry(
                                 x,
                                 y,
                                 z,
                                 fluidState,
                                 neighborIsSameFluid(blueprint, size, x, y + 1, z, fluid),
                                 neighborIsSameFluid(blueprint, size, x, y - 1, z, fluid),
                                 neighborIsSameFluid(blueprint, size, x, y, z - 1, fluid),
                                 neighborIsSameFluid(blueprint, size, x, y, z + 1, fluid),
                                 neighborIsSameFluid(blueprint, size, x - 1, y, z, fluid),
                                 neighborIsSameFluid(blueprint, size, x + 1, y, z, fluid)
                              ));
                           } else if (!shouldCullItemBlock(blueprint, size, x, y, z, state)) {
                              List<MutableQuad> quads = stateCache.computeIfAbsent(state, blockQuads);
                              if (!quads.isEmpty()) {
                                 plan.blockEntries.add(new BlockEntry(x, y, z, quads));
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return plan;
   }

   private static boolean shouldCullItemBlock(Blueprint blueprint, BlockPos size, int x, int y, int z, BlockState state) {
      if (!isPreviewOpaqueCube(state)) {
         return false;
      }

      for (Direction direction : Direction.values()) {
         BlockState neighbor = blueprintState(blueprint, size, x + direction.getStepX(), y + direction.getStepY(), z + direction.getStepZ());
         if (!isPreviewOpaqueCube(neighbor)) {
            return false;
         }
      }

      return true;
   }

   private static boolean isPreviewOpaqueCube(BlockState state) {
      return state != null && state.canOcclude() && state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
   }

   private static BlockState blueprintState(Blueprint blueprint, BlockPos size, int x, int y, int z) {
      if (x >= 0 && y >= 0 && z >= 0 && x < size.getX() && y < size.getY() && z < size.getZ()) {
         int idx = blueprint.data[Snapshot.posToIndex(size, x, y, z)];
         if (idx >= 0 && idx < blueprint.palette.size()) {
            ISchematicBlock schBlock = blueprint.palette.get(idx);
            return schBlock != null && !schBlock.isAir() ? schBlock.getBlockStateForRender() : null;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static boolean neighborIsPipe(Blueprint blueprint, BlockPos size, int nx, int ny, int nz) {
      if (nx < 0 || ny < 0 || nz < 0 || nx >= size.getX() || ny >= size.getY() || nz >= size.getZ()) {
         return false;
      }

      BlockPos neighbor = NEIGHBOR_SCRATCH.get().set(nx, ny, nz);
      int idx = blueprint.data[Snapshot.posToIndex(size, neighbor)];
      if (idx < 0 || idx >= blueprint.palette.size()) {
         return false;
      }

      ISchematicBlock schBlock = blueprint.palette.get(idx);
      if (schBlock == null) {
         return false;
      }

      BlockState nState = schBlock.getBlockStateForRender();
      return nState != null && PipePreviewModel.isPipe(nState);
   }

   private static PipeModelKey withBlueprintConnections(PipeModelKey base, Blueprint blueprint, BlockPos size, int x, int y, int z) {
      float[] connected = new float[6];

      for (Direction face : Direction.values()) {
         if (neighborIsPipe(blueprint, size, x + face.getStepX(), y + face.getStepY(), z + face.getStepZ())) {
            connected[face.ordinal()] = 0.25F;
         }
      }

      return new PipeModelKey(base.definition, base.center, base.sides, connected, base.colour, 0);
   }

   private static boolean neighborIsSameFluid(Blueprint blueprint, BlockPos size, int nx, int ny, int nz, Fluid fluid) {
      if (nx >= 0 && ny >= 0 && nz >= 0 && nx < size.getX() && ny < size.getY() && nz < size.getZ()) {
         BlockPos neighbor = NEIGHBOR_SCRATCH.get().set(nx, ny, nz);
         int idx = blueprint.data[Snapshot.posToIndex(size, neighbor)];
         if (idx >= 0 && idx < blueprint.palette.size()) {
            ISchematicBlock schBlock = blueprint.palette.get(idx);
            if (schBlock == null) {
               return false;
            }

            BlockState nState = schBlock.getBlockStateForRender();
            if (nState == null) {
               return false;
            }

            FluidState nFluid = nState.getFluidState();
            return !nFluid.isEmpty() && nFluid.is(fluid);
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   record BlockEntry(int x, int y, int z, List<MutableQuad> quads) {
   }

   record PipeEntry(int x, int y, int z, PipeModelKey pipeKey, List<PluggableModelKey> plugs) {
   }

   record FluidEntry(
      int x, int y, int z, FluidState fluidState, boolean cullTop, boolean cullBottom, boolean cullNorth, boolean cullSouth, boolean cullWest, boolean cullEast
   ) {
   }

   record TemplateEntry(int x, int y, int z, EnumSet<Direction> faces) {
   }

   private record PlanKey(Class<?> type, int sizeX, int sizeY, int sizeZ, int snapshotHash, int hashLength, int identity) {
      static PlanKey of(Snapshot snapshot) {
         BlockPos size = snapshot.size;
         byte[] hash = snapshot.key == null ? null : snapshot.key.hash;
         int hashLength = hash == null ? 0 : hash.length;
         int identity = hashLength == 0 ? System.identityHashCode(snapshot) : 0;
         return new PlanKey(
            snapshot.getClass(),
            size == null ? 0 : size.getX(),
            size == null ? 0 : size.getY(),
            size == null ? 0 : size.getZ(),
            Arrays.hashCode(hash),
            hashLength,
            identity
         );
      }
   }

   static final class PreviewPlan {
      final List<BlockEntry> blockEntries = new ArrayList<>();
      final List<PipeEntry> pipeEntries = new ArrayList<>();
      final List<FluidEntry> fluidEntries = new ArrayList<>();
      final List<TemplateEntry> templateEntries = new ArrayList<>();
   }
}
