/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.transport.client;

import buildcraft.api.transport.pipe.PipeDefinition;
import buildcraft.api.transport.pluggable.PipePluggable;
import buildcraft.lib.misc.SpriteUtil;
import buildcraft.transport.block.BlockPipeHolder;
import buildcraft.transport.pipe.Pipe;
import buildcraft.transport.tile.TilePipeHolder;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

final class PipeHolderParticles {
   private PipeHolderParticles() {
   }

   @FunctionalInterface
   interface Factory {
      Particle create(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, TextureAtlasSprite sprite);
   }

   record HitSpriteInfo(AABB aabb, TextureAtlasSprite sprite) {
   }

   static @Nullable HitSpriteInfo hitSpriteInfo(
      Level level, BlockPos pos, @Nullable HitResult target, Function<PipePluggable, @Nullable TextureAtlasSprite> pluggableSprite
   ) {
      if (!(target instanceof BlockHitResult blockHit && pos.equals(blockHit.getBlockPos()))) {
         return null;
      } else if (level.getBlockEntity(pos) instanceof TilePipeHolder tile) {
         double lx = blockHit.getLocation().x - pos.getX();
         double ly = blockHit.getLocation().y - pos.getY();
         double lz = blockHit.getLocation().z - pos.getZ();
         Direction plugDir = BlockPipeHolder.getHitPluggable(tile, lx, ly, lz);
         if (plugDir != null) {
            PipePluggable plug = tile.getPluggable(plugDir);
            if (plug != null) {
               AABB box = plug.getBoundingBox();
               TextureAtlasSprite sprite = pluggableSprite.apply(plug);
               if (sprite != null && box != null) {
                  return new HitSpriteInfo(box, sprite);
               }
            }
         }

         return pipeSpriteInfo(tile);
      } else {
         return null;
      }
   }

   static @Nullable HitSpriteInfo pipeSpriteInfo(TilePipeHolder tile) {
      Pipe pipe = tile.getPipe();
      if (pipe != null) {
         PipeDefinition def = pipe.getDefinition();
         if (def != null && def.textures != null && def.textures.length > 0) {
            TextureAtlasSprite sprite = SpriteUtil.getSprite(def.textures[0]);
            if (sprite != null) {
               return new HitSpriteInfo(new AABB(0.25, 0.25, 0.25, 0.75, 0.75, 0.75), sprite);
            }
         }
      }

      return null;
   }

   static boolean addHitEffects(
      Level level, @Nullable HitResult target, ParticleEngine manager, Function<PipePluggable, @Nullable TextureAtlasSprite> pluggableSprite, Factory factory
   ) {
      if (target instanceof BlockHitResult blockHit) {
         HitSpriteInfo info = hitSpriteInfo(level, blockHit.getBlockPos(), target, pluggableSprite);
         if (info != null) {
            BlockPos pos = blockHit.getBlockPos();
            Direction face = blockHit.getDirection();
            double x = pos.getX() + Math.random() * (info.aabb.maxX - info.aabb.minX) + info.aabb.minX;
            double y = pos.getY() + Math.random() * (info.aabb.maxY - info.aabb.minY) + info.aabb.minY;
            double z = pos.getZ() + Math.random() * (info.aabb.maxZ - info.aabb.minZ) + info.aabb.minZ;
            switch (face) {
               case DOWN:
                  y = pos.getY() + info.aabb.minY - 0.1;
                  break;
               case UP:
                  y = pos.getY() + info.aabb.maxY + 0.1;
                  break;
               case NORTH:
                  z = pos.getZ() + info.aabb.minZ - 0.1;
                  break;
               case SOUTH:
                  z = pos.getZ() + info.aabb.maxZ + 0.1;
                  break;
               case WEST:
                  x = pos.getX() + info.aabb.minX - 0.1;
                  break;
               case EAST:
                  x = pos.getX() + info.aabb.maxX + 0.1;
            }

            manager.add(factory.create((ClientLevel)level, x, y, z, 0.0, 0.0, 0.0, info.sprite));
            return true;
         }
      }

      return false;
   }

   static boolean addDestroyEffects(
      Level level, BlockPos pos, ParticleEngine manager, Function<PipePluggable, @Nullable TextureAtlasSprite> pluggableSprite, Factory factory
   ) {
      HitSpriteInfo info = hitSpriteInfo(level, pos, Minecraft.getInstance().hitResult, pluggableSprite);
      if (info == null && level.getBlockEntity(pos) instanceof TilePipeHolder tile) {
         info = pipeSpriteInfo(tile);
      }

      if (info == null) {
         return false;
      }

      double sizeX = info.aabb.maxX - info.aabb.minX;
      double sizeY = info.aabb.maxY - info.aabb.minY;
      double sizeZ = info.aabb.maxZ - info.aabb.minZ;
      int countX = (int)Math.max(2.0, 4.0 * sizeX);
      int countY = (int)Math.max(2.0, 4.0 * sizeY);
      int countZ = (int)Math.max(2.0, 4.0 * sizeZ);

      for (int x = 0; x < countX; x++) {
         for (int y = 0; y < countY; y++) {
            for (int z = 0; z < countZ; z++) {
               double _x = pos.getX() + info.aabb.minX + (x + 0.5) * sizeX / countX;
               double _y = pos.getY() + info.aabb.minY + (y + 0.5) * sizeY / countY;
               double _z = pos.getZ() + info.aabb.minZ + (z + 0.5) * sizeZ / countZ;
               manager.add(factory.create((ClientLevel)level, _x, _y, _z, _x - pos.getX() - 0.5, _y - pos.getY() - 0.5, _z - pos.getZ() - 0.5, info.sprite));
            }
         }
      }

      return true;
   }
}
