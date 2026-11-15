/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.transport.client;

import buildcraft.api.facades.IFacade;
import buildcraft.api.facades.IFacadePhasedState;
import buildcraft.api.transport.pluggable.PipePluggable;
import buildcraft.api.transport.pluggable.PluggableModelKey;
import buildcraft.fabric.client.block.ClientBlockExtensions;
import buildcraft.lib.misc.SpriteUtil;
import buildcraft.transport.client.model.PipePluggableQuadCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SingleQuadParticle.Layer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
//? if >= 26.1 {
import net.minecraft.client.resources.model.sprite.Material.Baked;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

public class PipeHolderClientExtensions implements ClientBlockExtensions {
   public static final PipeHolderClientExtensions INSTANCE = new PipeHolderClientExtensions();
   private final ItemStackRenderState renderState = new ItemStackRenderState();

   private PipeHolderClientExtensions() {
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
               //? if >= 26.1 {
               Baked particleMaterial = Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(state);
               TextureAtlasSprite sprite = particleMaterial != null ? particleMaterial.sprite() : null;
               //?} else {
               /*TextureAtlasSprite sprite = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getBlockModel(state).particleIcon();
               *///?}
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
               this.renderState.clear();
               ItemModelResolver resolver = mc.getItemModelResolver();
               resolver.appendItemLayers(this.renderState, stack, ItemDisplayContext.GUI, mc.level, null, 0);
               //? if >= 26.1 {
               Baked particleMat = this.renderState.pickParticleMaterial(mc.level.getRandom());
               TextureAtlasSprite sprite = particleMat != null ? particleMat.sprite() : null;
               //?} else {
               /*TextureAtlasSprite sprite = this.renderState.pickParticleIcon(mc.level.getRandom());
               *///?}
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

   private static class PipeBreakParticle extends SingleQuadParticle {
      private final float u0;
      private final float u1;
      private final float v0;
      private final float v1;

      PipeBreakParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, TextureAtlasSprite sprite) {
         super(level, x, y, z, xd, yd, zd, sprite);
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
      protected Layer getLayer() {
         //? if >= 26.1 {
         return Layer.OPAQUE_TERRAIN;
         //?} else {
         /*return Layer.TERRAIN;
         *///?}
      }
   }
}
