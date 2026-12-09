/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.builders.client.render;

import buildcraft.api.tiles.IControllable;
import buildcraft.builders.tile.TileArchitectTable;
import buildcraft.builders.tile.TileFiller;
import buildcraft.builders.tile.TileQuarry;
import buildcraft.lib.client.render.GeometrySink;
import buildcraft.lib.client.render.tile.LedRenderUtil;
import buildcraft.lib.client.render.tile.RenderPartCube;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class BuildersRenderGeometry {
   private static final RenderPartCube[] LED_ENERGY = new RenderPartCube[4];
   private static final RenderPartCube[] LED_STATE = new RenderPartCube[4];
   private static final RenderPartCube[] ARCHITECT_LED_ENERGY = new RenderPartCube[4];
   private static final RenderPartCube[] ARCHITECT_LED_STATE = new RenderPartCube[4];

   static {
      for (int i = 0; i < 4; i++) {
         Direction face = Direction.from2DDataValue(i);
         LED_ENERGY[i] = new RenderPartCube();
         LED_STATE[i] = new RenderPartCube();
         LedRenderUtil.setFacePosition(LED_ENERGY[i], face, 0.025, 0.09375, 0.84375);
         LedRenderUtil.setFacePosition(LED_STATE[i], face, 0.025, 0.21875, 0.84375);
         ARCHITECT_LED_ENERGY[i] = new RenderPartCube();
         ARCHITECT_LED_STATE[i] = new RenderPartCube();
         LedRenderUtil.setFacePosition(ARCHITECT_LED_ENERGY[i], face, 0.025, 0.15625, 0.21875);
         LedRenderUtil.setFacePosition(ARCHITECT_LED_STATE[i], face, 0.025, 0.28125, 0.21875);
      }
   }

   private BuildersRenderGeometry() {
   }

   public static void extractQuarry(TileQuarry tile, QuarryRenderState state) {
      BlockState blockState = tile.getBlockState();
      Direction front = blockState.hasProperty(HorizontalDirectionalBlock.FACING)
         ? blockState.getValue(HorizontalDirectionalBlock.FACING)
         : Direction.NORTH;
      state.rear = front.getOpposite();
      boolean hasPower = tile.hasPower();
      boolean hasTask = tile.isMining();
      state.energyColour = LedRenderUtil.energyColour((float)tile.getBattery().getStored() / tile.getBattery().getCapacity());
      state.stateColour = LedRenderUtil.stateColour(hasPower && hasTask, !hasPower && hasTask);
   }

   public static void renderQuarryLeds(QuarryRenderState state, PoseStack poseStack, GeometrySink sink) {
      poseStack.pushPose();

      for (int i = 0; i < 4; i++) {
         Direction dir = Direction.from2DDataValue(i);
         if (dir != state.rear) {
            Direction skipFace = dir.getOpposite();
            LedRenderUtil.submit(poseStack, sink, LED_ENERGY[i], skipFace, state.energyColour);
            LedRenderUtil.submit(poseStack, sink, LED_STATE[i], skipFace, state.stateColour);
         }
      }

      poseStack.popPose();
   }

   public static void extractFiller(TileFiller tile, FillerRenderState state) {
      boolean active = tile.getControlMode() != IControllable.Mode.OFF && !tile.isFinished();
      boolean ready = tile.hasPower() && tile.isValid();
      state.energyColour = LedRenderUtil.energyColour((float)tile.getBattery().getStored() / tile.getBattery().getCapacity());
      state.stateColour = LedRenderUtil.stateColour(active && ready, active && !ready);
   }

   public static void renderFillerLeds(FillerRenderState state, PoseStack poseStack, GeometrySink sink) {
      poseStack.pushPose();

      for (int i = 0; i < 4; i++) {
         Direction skipFace = Direction.from2DDataValue(i).getOpposite();
         LedRenderUtil.submit(poseStack, sink, LED_ENERGY[i], skipFace, state.energyColour);
         LedRenderUtil.submit(poseStack, sink, LED_STATE[i], skipFace, state.stateColour);
      }

      poseStack.popPose();
   }

   public static void extractArchitectTable(TileArchitectTable tile, ArchitectTableRenderState state) {
      BlockState blockState = tile.getBlockState();
      if (blockState.hasProperty(HorizontalDirectionalBlock.FACING)) {
         state.facing = blockState.getValue(HorizontalDirectionalBlock.FACING);
         state.skipFace = state.facing.getOpposite();
         state.energyColour = LedRenderUtil.COLOUR_OFF;
         state.stateColour = LedRenderUtil.stateColour(tile.isScanning(), !tile.getIsValid());
      } else {
         state.facing = null;
      }
   }

   public static void renderArchitectTableLeds(ArchitectTableRenderState state, PoseStack poseStack, GeometrySink sink) {
      if (state.facing != null) {
         int i = state.facing.get2DDataValue();
         poseStack.pushPose();
         LedRenderUtil.submit(poseStack, sink, ARCHITECT_LED_ENERGY[i], state.skipFace, state.energyColour);
         LedRenderUtil.submit(poseStack, sink, ARCHITECT_LED_STATE[i], state.skipFace, state.stateColour);
         poseStack.popPose();
      }
   }
}
