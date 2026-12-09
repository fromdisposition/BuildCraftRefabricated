/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.transport.client.model;

import buildcraft.api.transport.pluggable.PipePluggable;
import buildcraft.api.transport.pluggable.PluggableModelKey;
import buildcraft.transport.client.model.key.PipeModelKey;
import buildcraft.transport.tile.TilePipeHolder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.core.Direction;

public class ModelPipe {
   public static final int PIPE_PAINT_ALPHA = 76;

   public static void renderCutoutPluggables(TilePipeHolder tile, Pose pose, VertexConsumer buffer, int light) {
      if (tile != null && tile.getPipe() != null) {
         int tinted = 0;

         for (Direction side : Direction.values()) {
            PipePluggable plug = tile.getPluggable(side);
            PluggableModelKey key = plug == null ? null : plug.getModelRenderKey("cutout");
            if (key != null) {
               if (key.hasWorldTint()) {
                  tinted |= 1 << side.ordinal();
               } else {
                  PipePluggableQuadCache.renderCutout(key, pose, buffer, light);
               }
            }
         }

         for (Direction side : Direction.values()) {
            if ((tinted & 1 << side.ordinal()) != 0) {
               PluggableModelKey key = tile.getPluggable(side).getModelRenderKey("cutout");
               PipePluggableQuadCache.renderCutoutTintResolved(key, pose, buffer, light, tile.getLevel(), tile.getBlockPos());
            }
         }
      }
   }

   public static void renderTranslucentPluggables(TilePipeHolder tile, Pose pose, VertexConsumer buffer, int light) {
      if (tile != null && tile.getPipe() != null) {
         // Dye tint does not survive the BakedQuad bake, so it is applied here at render time instead.
         for (Direction side : Direction.values()) {
            PipePluggable plug = tile.getPluggable(side);
            if (plug != null) {
               PluggableModelKey key = plug.getModelRenderKey("translucent");
               if (key != null) {
                  PipePluggableQuadCache.renderTranslucent(key, pose, buffer, light);
               }
            }
         }
      }
   }

   public static void renderDirect(PipeModelKey modelKey, Pose pose, VertexConsumer buffer, int light) {
      if (modelKey != null) {
         PipeMutableQuadCache.renderBer(modelKey.bodyKey(), pose, buffer, light);
      }
   }

   public static void renderMaskOverlay(PipeModelKey modelKey, Pose pose, VertexConsumer buffer, int light, int alpha) {
      if (modelKey != null) {
         PipeMutableQuadCache.renderMask(modelKey.bodyKey(), pose, buffer, light, alpha);
      }
   }
}
