/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.lib.client.sprite;

import buildcraft.lib.client.texture.BcTextureAtlases;
import buildcraft.api.core.render.ISprite;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;

public class SpriteHolderRegistry {
   private static volatile int atlasGeneration;

   public static SpriteHolderRegistry.SpriteHolder getHolder(String location) {
      return new SpriteHolderRegistry.SpriteHolder(location);
   }

   public static void onAtlasUploaded() {
      atlasGeneration++;
   }

   public static class SpriteHolder implements ISprite {
      private final String location;
      private final Identifier resourceLocation;
      private TextureAtlasSprite cachedSprite;
      private int cachedGeneration;

      public SpriteHolder(String location) {
         this.location = location;
         this.resourceLocation = Identifier.parse(location);
      }

      public String getLocation() {
         return this.location;
      }

      public TextureAtlasSprite getSprite() {
         int generation = atlasGeneration;
         if (this.cachedSprite == null || this.cachedGeneration != generation) {
            TextureAtlasSprite resolved;
            try {
               resolved = this.resolveSprite();
            } catch (Exception e) {
               return null;
            }

            if (resolved == null || BcTextureAtlases.isMissing(resolved)) {
               this.cachedSprite = null;
               return resolved;
            }

            this.cachedSprite = resolved;
            this.cachedGeneration = generation;
         }

         return this.cachedSprite;
      }

      public Identifier getAtlasLocation() {
         TextureAtlasSprite sprite = this.getSprite();
         return sprite != null ? sprite.atlasLocation() : BcTextureAtlases.BLOCKS_TEXTURE;
      }

      private TextureAtlasSprite resolveSprite() {
         Minecraft minecraft = Minecraft.getInstance();
         TextureAtlasSprite block = BcTextureAtlases.getBlockSprite(minecraft, this.resourceLocation);
         if (!BcTextureAtlases.isMissing(block)) {
            return block;
         }

         TextureAtlasSprite item = BcTextureAtlases.getItemSprite(minecraft, this.resourceLocation);
         if (!BcTextureAtlases.isMissing(item)) {
            return item;
         }

         return BcTextureAtlases.getGuiSprite(minecraft, this.resourceLocation);
      }

      public void invalidate() {
         this.cachedSprite = null;
      }

      @Override
      public double getInterpU(double u) {
         TextureAtlasSprite sprite = this.getSprite();
         return sprite == null ? (float)u : sprite.getU((float)u);
      }

      @Override
      public double getInterpV(double v) {
         TextureAtlasSprite sprite = this.getSprite();
         return sprite == null ? (float)v : sprite.getV((float)v);
      }
   }
}
