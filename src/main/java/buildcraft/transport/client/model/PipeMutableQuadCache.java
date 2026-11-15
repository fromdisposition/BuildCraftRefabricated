/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.transport.client.model;

import buildcraft.lib.client.model.BakedQuadTemplateCache;
import buildcraft.lib.client.model.MutableQuad;
import buildcraft.transport.client.model.key.PipeBaseCutoutKey;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class PipeMutableQuadCache {
   private static final Map<PipeBaseCutoutKey, Entry> ENTRIES = new ConcurrentHashMap<>();

   private PipeMutableQuadCache() {
   }

   public static void clear() {
      ENTRIES.clear();
   }

   private static Entry entry(PipeBaseCutoutKey key) {
      return ENTRIES.computeIfAbsent(key, Entry::new);
   }

   /** Safe to call from chunk-build worker threads. */
   public static List<MutableQuad> cutoutQuads(PipeBaseCutoutKey key) {
      return entry(key).cutout;
   }

   /** Safe to call from chunk-build worker threads: the map is concurrent and the generator only reads immutables. */
   public static List<MutableQuad> maskQuads(PipeBaseCutoutKey key, int alpha) {
      return entry(key).mask(alpha);
   }

   public static MutableQuad renderScratch() {
      return BakedQuadTemplateCache.renderScratch();
   }

   public static void renderBer(PipeBaseCutoutKey key, Pose pose, VertexConsumer buffer, int light) {
      render(entry(key).berTemplates(), pose, buffer, light);
   }

   public static void renderMask(PipeBaseCutoutKey key, Pose pose, VertexConsumer buffer, int light, int alpha) {
      render(maskQuads(key, alpha), pose, buffer, light);
   }

   private static void render(List<MutableQuad> templates, Pose pose, VertexConsumer buffer, int light) {
      MutableQuad scratch = BakedQuadTemplateCache.renderScratch();

      for (MutableQuad template : templates) {
         scratch.copyFrom(template);
         scratch.lighti(light);
         scratch.render(pose, buffer);
      }
   }

   private static final class Entry {
      final PipeBaseCutoutKey key;
      final List<MutableQuad> cutout;
      private volatile List<MutableQuad> berTemplates;
      private volatile List<MutableQuad> maskPaint;
      private volatile List<MutableQuad> maskOpaque;

      Entry(PipeBaseCutoutKey key) {
         this.key = key;
         this.cutout = PipeBaseModelGenStandard.cutout(key);
      }

      List<MutableQuad> berTemplates() {
         List<MutableQuad> templates = this.berTemplates;
         if (templates == null) {
            templates = new ArrayList<>(this.cutout.size());

            for (MutableQuad quad : this.cutout) {
               MutableQuad template = new MutableQuad().fromBakedBlock(quad.toBakedBlock());
               template.setCalculatedDiffuse();
               templates.add(template);
            }

            this.berTemplates = templates;
         }

         return templates;
      }

      List<MutableQuad> mask(int alpha) {
         if (alpha == ModelPipe.PIPE_PAINT_ALPHA) {
            List<MutableQuad> quads = this.maskPaint;
            if (quads == null) {
               this.maskPaint = quads = PipeBaseModelGenStandard.mask(this.key, alpha);
            }

            return quads;
         } else if (alpha == 255) {
            List<MutableQuad> quads = this.maskOpaque;
            if (quads == null) {
               this.maskOpaque = quads = PipeBaseModelGenStandard.mask(this.key, alpha);
            }

            return quads;
         } else {
            return PipeBaseModelGenStandard.mask(this.key, alpha);
         }
      }
   }
}
