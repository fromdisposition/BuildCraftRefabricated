/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.transport.client.model;

import buildcraft.api.transport.pluggable.IPluggableStaticBaker;
import buildcraft.api.transport.pluggable.PluggableModelKey;
import buildcraft.lib.client.model.BakedQuadTemplateCache;
import buildcraft.lib.client.model.MutableQuad;
import buildcraft.lib.client.model.MutableVertex;
import buildcraft.transport.client.PipeRegistryClient;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public final class PipePluggableQuadCache {
   private static final BakedQuadTemplateCache<PluggableModelKey> CUTOUT = new BakedQuadTemplateCache<>(PipePluggableQuadCache::bake);
   private static final BakedQuadTemplateCache<PluggableModelKey> TRANSLUCENT = new BakedQuadTemplateCache<>(PipePluggableQuadCache::bake, false);

   private PipePluggableQuadCache() {
   }

   public static void clear() {
      CUTOUT.clear();
      TRANSLUCENT.clear();
   }

   private static <K extends PluggableModelKey> List<BakedQuad> bake(K key) {
      IPluggableStaticBaker<K> baker = PipeRegistryClient.getPlugBaker(key);
      return baker == null ? List.of() : baker.bake(key);
   }

   public static List<MutableQuad> cutoutTemplates(PluggableModelKey key) {
      return CUTOUT.templates(key);
   }

   public static void renderCutout(PluggableModelKey key, Pose pose, VertexConsumer buffer, int light) {
      CUTOUT.render(key, pose, buffer, light);
   }

   /** Resolver returns -1 for untinted; the colour multiplies the vertex colour so the baked face shade survives. */
   public static void renderCutoutTintResolved(
      PluggableModelKey key, Pose pose, VertexConsumer buffer, int light, @Nullable Level level, @Nullable BlockPos pos
   ) {
      MutableQuad scratch = BakedQuadTemplateCache.renderScratch();

      for (MutableQuad template : CUTOUT.templates(key)) {
         scratch.copyFrom(template);
         int tint = template.getTint();
         if (tint >= 0) {
            int rgb = key.resolveWorldTint(tint, level, pos);
            if (rgb != -1) {
               multiplyColour(scratch.vertex_0, rgb);
               multiplyColour(scratch.vertex_1, rgb);
               multiplyColour(scratch.vertex_2, rgb);
               multiplyColour(scratch.vertex_3, rgb);
            }
         }

         scratch.lighti(light);
         scratch.render(pose, buffer);
      }
   }

   private static void multiplyColour(MutableVertex vertex, int rgb) {
      vertex.colouri(
         (vertex.colour_r & 0xFF) * (rgb >> 16 & 0xFF) / 255,
         (vertex.colour_g & 0xFF) * (rgb >> 8 & 0xFF) / 255,
         (vertex.colour_b & 0xFF) * (rgb & 0xFF) / 255,
         vertex.colour_a & 0xFF
      );
   }

   /** Rendered per pluggable: BakedQuad bake drops per-vertex colour, so tint applies here. */
   public static void renderTranslucent(PluggableModelKey key, Pose pose, VertexConsumer buffer, int light) {
      int tint = key.getTintColour();
      if (tint != -1) {
         TRANSLUCENT.renderTinted(key, pose, buffer, light, tint);
      } else {
         TRANSLUCENT.render(key, pose, buffer, light);
      }
   }
}
