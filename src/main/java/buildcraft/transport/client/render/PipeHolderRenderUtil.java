/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.transport.client.render;

import buildcraft.api.transport.pipe.IPipeFlowRenderer;
import buildcraft.api.transport.pipe.PipeFlow;
import buildcraft.api.transport.pluggable.IPlugDynamicRenderer;
import buildcraft.api.transport.pluggable.PipePluggable;
import buildcraft.lib.client.model.MutableQuad;
import buildcraft.lib.fluid.stack.FluidStack;
import buildcraft.transport.client.PipeRegistryClient;
import buildcraft.transport.client.model.PipeMutableQuadCache;
import buildcraft.transport.pipe.Pipe;
import buildcraft.transport.pipe.flow.PipeFlowFluids;
import buildcraft.transport.pipe.flow.PipeFlowItems;
import buildcraft.transport.tile.TilePipeHolder;
import buildcraft.transport.wire.WireManager;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;

public final class PipeHolderRenderUtil {
   static final Direction[] FACES = Direction.values();

   private PipeHolderRenderUtil() {
   }

   public static boolean hasDynamicContent(TilePipeHolder tile) {
      if (tile.hasPluggables()) {
         return true;
      }

      WireManager wires = tile.getWireManager();
      if (wires != null && (!wires.parts.isEmpty() || !wires.betweens.isEmpty())) {
         return true;
      }

      Pipe pipe = tile.getPipe();
      if (pipe == null) {
         return false;
      }

      if (pipe.behaviour != null && PipeRegistryClient.getBehaviourRenderer(pipe.behaviour) != null) {
         return true;
      }

      PipeFlow flow = pipe.flow;
      if (flow instanceof PipeFlowItems items) {
         return items.doesContainItems();
      } else if (flow instanceof PipeFlowFluids fluids) {
         FluidStack forRender = fluids.getFluidStackForRender();
         return forRender != null && !forRender.isEmpty();
      } else {
         // Keep rendering if a flow renderer is registered; its live state is not cheap to probe here.
         return flow != null && PipeRegistryClient.getFlowRenderer(flow) != null;
      }
   }

   static boolean hasDynamicPlugs(TilePipeHolder pipe) {
      for (Direction facing : FACES) {
         PipePluggable plug = pipe.getPluggable(facing);
         if (plug != null && PipeRegistryClient.getPlugRenderer(plug) != null) {
            return true;
         }
      }

      return false;
   }

   static void renderColourOverlayQuads(Pose pose, VertexConsumer buffer, DyeColor colour, int light) {
      MutableQuad[] colourQuads = PipeItemColourQuads.get(colour);
      if (colourQuads != null) {
         MutableQuad scratch = PipeMutableQuadCache.renderScratch();

         for (MutableQuad template : colourQuads) {
            if (template != null) {
               scratch.copyFrom(template);
               scratch.lighti(light);
               scratch.render(pose, buffer);
            }
         }
      }
   }

   static void applyDirectionRotation(PoseStack ps, Direction dir) {
      switch (dir) {
         case NORTH:
            ps.rotate(Axis.YP.rotationDegrees(180.0F));
            break;
         case EAST:
            ps.rotate(Axis.YP.rotationDegrees(90.0F));
            break;
         case WEST:
            ps.rotate(Axis.YP.rotationDegrees(-90.0F));
            break;
         case UP:
            ps.rotate(Axis.XP.rotationDegrees(-90.0F));
            break;
         case DOWN:
            ps.rotate(Axis.XP.rotationDegrees(90.0F));
            break;
         case SOUTH:
         default:
            break;
      }
   }

   static <P extends PipePluggable> void renderPluggable(
      P plug, double x, double y, double z, float partialTicks, VertexConsumer plugBuffer, PoseStack poseStack
   ) {
      IPlugDynamicRenderer<P> renderer = PipeRegistryClient.getPlugRenderer(plug);
      if (renderer != null) {
         renderer.render(plug, x, y, z, partialTicks, plugBuffer, poseStack);
      }
   }

   static <F extends PipeFlow> void renderFlow(F flow, double x, double y, double z, float partialTicks, VertexConsumer buffer, Pose pose) {
      IPipeFlowRenderer<F> renderer = PipeRegistryClient.getFlowRenderer(flow);
      if (renderer != null) {
         renderer.render(flow, x, y, z, partialTicks, buffer, pose);
      }
   }
}
