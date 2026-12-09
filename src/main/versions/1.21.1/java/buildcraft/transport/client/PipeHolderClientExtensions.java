/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.transport.client;

import buildcraft.api.facades.IFacade;
import buildcraft.api.facades.IFacadePhasedState;
import buildcraft.api.transport.pipe.PipeDefinition;
import buildcraft.api.transport.pluggable.PipePluggable;
import buildcraft.api.transport.pluggable.PluggableModelKey;
import buildcraft.fabric.client.block.ClientBlockExtensions;
import buildcraft.lib.misc.SpriteUtil;
import buildcraft.transport.client.model.PipePluggableQuadCache;
import buildcraft.transport.tile.TilePipeHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

/**
 * Reimplements the pipe break/landing particles using the classic {@code ItemRenderer.getModel(...).getParticleIcon()}
 * pipeline; the 1.21.5 ItemStackRenderState/ItemModelResolver pipeline is unavailable here.
 */
public class PipeHolderClientExtensions implements ClientBlockExtensions {
   public static final PipeHolderClientExtensions INSTANCE = new PipeHolderClientExtensions();

   private PipeHolderClientExtensions() {
   }

   /** Common return type so the caller stays dist-clean. */
   @Nullable
   public static BlockHitResult clientBlockHit() {
      return Minecraft.getInstance().hitResult instanceof BlockHitResult blockHit ? blockHit : null;
   }

   /** The local client player as the common {@link Player} type (hides the client-only LocalPlayer). */
   @Nullable
   public static Player clientPlayer() {
      return Minecraft.getInstance().player;
   }

   private @Nullable TextureAtlasSprite getPluggableSprite(PipePluggable pluggable) {
      if (pluggable instanceof IFacade facade) {
         IFacadePhasedState[] states = facade.getPhasedStates();
         if (states != null && states.length > 0) {
            BlockState state = states[0].getState().getBlockState();
            if (state != null) {
               TextureAtlasSprite sprite = Minecraft.getInstance()
                  .getBlockRenderer()
                  .getBlockModelShaper()
                  .getBlockModel(state)
                  .getParticleIcon();
               if (sprite != null && sprite != SpriteUtil.missingSprite()) {
                  return sprite;
               }
            }
         }

         return null;
      } else {
         PluggableModelKey key = pluggable.getModelRenderKey("cutout");
         if (key != null && !PipePluggableQuadCache.cutoutTemplates(key).isEmpty()) {
            TextureAtlasSprite quadSprite = PipePluggableQuadCache.cutoutTemplates(key).get(0).getSprite();
            if (quadSprite != null) {
               return quadSprite;
            }
         }

         ItemStack stack = pluggable.getPickStack();
         if (!stack.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
               TextureAtlasSprite sprite = mc.getItemRenderer().getModel(stack, mc.level, null, 0).getParticleIcon();
               if (sprite != null && sprite != SpriteUtil.missingSprite()) {
                  return sprite;
               }
            }
         }

         return null;
      }
   }

   @Override
   public boolean addHitEffects(BlockState state, Level level, @Nullable HitResult target, ParticleEngine manager) {
      return PipeHolderParticles.addHitEffects(level, target, manager, this::getPluggableSprite, PipeHolderClientExtensions.PipeBreakParticle::new);
   }

   @Override
   public boolean addDestroyEffects(BlockState state, Level level, BlockPos pos, ParticleEngine manager) {
      return PipeHolderParticles.addDestroyEffects(level, pos, manager, this::getPluggableSprite, PipeHolderClientExtensions.PipeBreakParticle::new);
   }

   public static boolean spawnRunningParticle(
      Level level, BlockPos pos, double entityX, double entityZ, double entityWidth, double motionX, double motionZ, double minY
   ) {
      if (!level.isClientSide()) {
         return false;
      }

      if (level.getBlockEntity(pos) instanceof TilePipeHolder tile && tile.getPipe() != null) {
         TextureAtlasSprite sprite = null;
         PipePluggable upPlug = tile.getPluggable(Direction.UP);
         if (upPlug != null) {
            sprite = INSTANCE.getPluggableSprite(upPlug);
         }

         if (sprite == null) {
            PipeDefinition def = tile.getPipe().getDefinition();
            if (def.textures != null && def.textures.length > 0) {
               sprite = SpriteUtil.getSprite(def.textures[0]);
               if (sprite == SpriteUtil.missingSprite()) {
                  sprite = null;
               }
            }
         }

         if (sprite == null) {
            return false;
         }

         RandomSource random = level.getRandom();
         double x = entityX + (random.nextFloat() - 0.5) * entityWidth;
         double y = minY + 0.1;
         double z = entityZ + (random.nextFloat() - 0.5) * entityWidth;
         PipeHolderClientExtensions.PipeBreakParticle particle = new PipeHolderClientExtensions.PipeBreakParticle(
            (ClientLevel)level, x, y, z, -motionX * 4.0, 1.5, -motionZ * 4.0, sprite
         );
         particle.setLifetime(particle.getLifetime() / 2);
         Minecraft.getInstance().particleEngine.add(particle);
         return true;
      } else {
         return false;
      }
   }

   public static void spawnLandingParticles(Level level, BlockPos pos, double x, double y, double z, int numberOfParticles) {
      if (level instanceof ClientLevel clientLevel) {
         PipeHolderParticles.HitSpriteInfo info = null;
         if (level.getBlockEntity(pos) instanceof TilePipeHolder tile) {
            PipePluggable upPlug = tile.getPluggable(Direction.UP);
            if (upPlug != null) {
               TextureAtlasSprite sprite = INSTANCE.getPluggableSprite(upPlug);
               AABB box = upPlug.getBoundingBox();
               if (sprite != null && box != null) {
                  info = new PipeHolderParticles.HitSpriteInfo(box, sprite);
               }
            }

            if (info == null) {
               info = PipeHolderParticles.pipeSpriteInfo(tile);
            }
         }

         if (info != null) {
            RandomSource random = level.getRandom();

            for (int i = 0; i < numberOfParticles; i++) {
               double px = x + (random.nextFloat() - 0.5) * 0.5;
               double py = y;
               double pz = z + (random.nextFloat() - 0.5) * 0.5;
               double motionX = random.nextGaussian() * 0.15;
               double motionY = random.nextGaussian() * 0.15;
               double motionZ = random.nextGaussian() * 0.15;
               PipeHolderClientExtensions.PipeBreakParticle particle = new PipeHolderClientExtensions.PipeBreakParticle(
                  clientLevel, px, py, pz, motionX, motionY, motionZ, info.sprite()
               );
               Minecraft.getInstance().particleEngine.add(particle);
            }
         }
      }
   }

   private static class PipeBreakParticle extends SingleQuadParticle {
      private final float u0;
      private final float u1;
      private final float v0;
      private final float v1;

      PipeBreakParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, TextureAtlasSprite sprite) {
         super(level, x, y, z, xd, yd, zd);
         this.gravity = 1.0F;
         this.quadSize /= 2.0F;
         float uRange = sprite.getU1() - sprite.getU0();
         float vRange = sprite.getV1() - sprite.getV0();
         float cellU = uRange / 4.0F;
         float cellV = vRange / 4.0F;
         this.u0 = sprite.getU0() + this.random.nextInt(4) * cellU;
         this.v0 = sprite.getV0() + this.random.nextInt(4) * cellV;
         this.u1 = this.u0 + cellU;
         this.v1 = this.v0 + cellV;
      }

      @Override
      protected float getU0() {
         return this.u0;
      }

      @Override
      protected float getU1() {
         return this.u1;
      }

      @Override
      protected float getV0() {
         return this.v0;
      }

      @Override
      protected float getV1() {
         return this.v1;
      }

      @Override
      public ParticleRenderType getRenderType() {
         return ParticleRenderType.TERRAIN_SHEET;
      }
   }
}
