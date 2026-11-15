/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.lib.debug;

import buildcraft.api.core.BCLog;
import buildcraft.builders.client.render.AdvDebuggerQuarry;
import buildcraft.builders.tile.TileQuarry;
import buildcraft.silicon.client.render.AdvDebuggerLaser;
import buildcraft.silicon.tile.TileLaser;
import com.mojang.blaze3d.vertex.PoseStack;
//? if >= 26.1 {
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.AfterTranslucentFeatures;
//?} else if >= 1.21.10 {
/*import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
*///?}
import buildcraft.lib.client.render.laser.LaserBatch;
import net.minecraft.client.Minecraft;
//? if >= 26.2 {
import net.minecraft.client.renderer.SubmitNodeStorage;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

public final class AdvDebugRenderer {
   private static boolean loggedFailure;

   private AdvDebugRenderer() {
   }

   public static void register() {
      //? if >= 26.2 {
      LevelRenderEvents.AFTER_TRANSLUCENT_FEATURES.register((AfterTranslucentFeatures)context -> {
         LaserBatch.setNodeStorage((SubmitNodeStorage) context.submitNodeCollector());
         runOverlay(context.poseStack(), context.levelState().cameraRenderState.pos);
      });
      //?} else if >= 26.1 {
      /*LevelRenderEvents.AFTER_TRANSLUCENT_FEATURES.register((AfterTranslucentFeatures)context ->
         runOverlay(context.poseStack(), context.levelState().cameraRenderState.pos)
      );
      *///?} else if >= 1.21.10 {
      /*WorldRenderEvents.END_MAIN.register(context ->
         runOverlay(context.matrices(), context.worldState().cameraRenderState.pos)
      );
      *///?}
      // No 1.21.1 branch: the overlay is dev-only and the WorldRenderEvents API differs there.
   }

   private static void runOverlay(PoseStack poseStack, Vec3 cameraPos) {
      BlockPos target = BCAdvDebugging.INSTANCE.getClientTarget();
      if (target != null) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && mc.level != null) {
            BlockEntity be = mc.level.getBlockEntity(target);
            if (!(be instanceof IAdvDebugTarget)) {
               BCAdvDebugging.INSTANCE.clear();
            } else {
               renderOptionalOverlay(be, poseStack, cameraPos);
            }
         }
      }
   }

   private static void renderOptionalOverlay(BlockEntity be, PoseStack poseStack, Vec3 cameraPos) {
      try {
         //? if >= 26.2 {
         if (be instanceof TileQuarry quarry) {
            AdvDebuggerQuarry.render(quarry, poseStack, cameraPos);
         } else if (be instanceof TileLaser laser) {
            AdvDebuggerLaser.render(laser, poseStack, cameraPos);
         }
         //?} else {
         /*BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
         if (be instanceof TileQuarry quarry) {
            AdvDebuggerQuarry.render(quarry, poseStack, buffers, cameraPos);
         } else if (be instanceof TileLaser laser) {
            AdvDebuggerLaser.render(laser, poseStack, buffers, cameraPos);
         }
         *///?}
      } catch (Throwable t) {
         if (!loggedFailure) {
            loggedFailure = true;
            BCLog.logger.warn("[lib.debug] Advanced debugger overlay failed to render; further failures are not logged", t);
         }
      }
   }
}
