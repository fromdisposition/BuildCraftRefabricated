/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.lib.fabric.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
//? if < 26.1 {
/*import buildcraft.fabric.fluid.BcFluidTags;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import java.util.Set;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

// Stands in for Fabric's EntityFluidInteractionRegistry (WATER_LIKE), absent from the 1.21.x Fabric API.
// Swimming, sprinting and boat/mob floating stay off deliberately, matching the non-swimming 26.x FluidBehavior.
@Mixin(Entity.class)
public abstract class EntityBcFluidPhysicsMixin {
   //? if < 26.1 {
   /*@Shadow protected boolean wasTouchingWater;
   @Shadow @Final private Set<TagKey<Fluid>> fluidOnEyes;
   @Shadow protected Object2DoubleMap<TagKey<Fluid>> fluidHeight;

   @Shadow public abstract boolean updateFluidHeightAndDoFluidPushing(TagKey<Fluid> tag, double speed);

   @Shadow public abstract void resetFallDistance();

   @Inject(method = "updateInWaterStateAndDoWaterCurrentPushing", at = @At("TAIL"))
   private void buildcraft$bcLiquidCurrentPush(CallbackInfo ci) {
      if (this.updateFluidHeightAndDoFluidPushing(BcFluidTags.BC_LIQUIDS, 0.014)) {
         if (!this.wasTouchingWater) {
            this.resetFallDistance();
         }
         this.wasTouchingWater = true;
      }
   }

   @ModifyReturnValue(method = "isEyeInFluid", at = @At("RETURN"))
   private boolean buildcraft$bcLiquidEye(boolean original, @Local(argsOnly = true) TagKey<Fluid> tag) {
      return original || tag == FluidTags.WATER && this.fluidOnEyes.contains(BcFluidTags.BC_LIQUIDS);
   }

   @ModifyReturnValue(method = "getFluidHeight", at = @At("RETURN"))
   private double buildcraft$bcLiquidHeight(double original, @Local(argsOnly = true) TagKey<Fluid> tag) {
      if (tag == FluidTags.WATER) {
         double bcHeight = this.fluidHeight.getDouble(BcFluidTags.BC_LIQUIDS);
         if (bcHeight > 0.0) {
            return Math.max(original, bcHeight);
         }
      }
      return original;
   }
   *///?}
}
