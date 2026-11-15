/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.lib.client.fluid;

import buildcraft.lib.client.render.GeometrySink;
import buildcraft.lib.fluid.registry.FluidSmoother;
import buildcraft.lib.fluid.stack.FluidStack;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;

public final class BcFluidBerHelper {
   private BcFluidBerHelper() {
   }

   public static void renderSmoothedFluid(
      FluidSmoother smoother, BcFluidBerHelper.TankBounds bounds, PoseStack poseStack, GeometrySink sink, int light, float partialTicks
   ) {
      FluidSmoother.FluidStackInterp interp = smoother.getFluidForRender(partialTicks);
      if (interp != null && !(interp.amount() <= 0.0)) {
         FluidStack fluid = interp.fluid();
         int capacity = smoother.getCapacity();
         if (capacity > 0) {
            BcFluidAppearance appearance = BcFluidAppearanceCache.get(fluid);
            if (appearance != null) {
               renderTankBox(bounds, appearance, fluid, interp.amount(), capacity, poseStack, sink, light);
            }
         }
      }
   }

   public static void renderTankBox(
      BcFluidBerHelper.TankBounds bounds, BcFluidAppearance appearance, FluidStack fluid, double amount, int capacity, PoseStack poseStack, GeometrySink sink, int light
   ) {
      float shrink = 0.015625F;
      float minX = bounds.minX / 16.0F + shrink;
      float minY = bounds.minY / 16.0F + shrink;
      float minZ = bounds.minZ / 16.0F + shrink;
      float maxX = bounds.maxX / 16.0F - shrink;
      float maxY = bounds.maxY / 16.0F - shrink;
      float maxZ = bounds.maxZ / 16.0F - shrink;
      RenderType renderType = BcFluidAppearanceCache.renderType(appearance);
      sink.submit(poseStack, renderType, (pose, buffer) -> BcFluidTankRenderer.renderFilledBox(
         pose, buffer, appearance.sprite(), minX, minY, minZ, maxX, maxY, maxZ, fluid, amount, capacity, true, true, light, OverlayTexture.NO_OVERLAY
      ));
   }

   public static final class TankBounds {
      public final float minX;
      public final float minY;
      public final float minZ;
      public final float maxX;
      public final float maxY;
      public final float maxZ;

      public TankBounds(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
         this.minX = minX;
         this.minY = minY;
         this.minZ = minZ;
         this.maxX = maxX;
         this.maxY = maxY;
         this.maxZ = maxZ;
      }

      public BcFluidBerHelper.TankBounds rotateY() {
         float newMinX = 16.0F - this.maxZ;
         float newMinZ = this.minX;
         float newMaxX = 16.0F - this.minZ;
         float newMaxZ = this.maxX;
         return new BcFluidBerHelper.TankBounds(
            Math.min(newMinX, newMaxX), this.minY, Math.min(newMinZ, newMaxZ), Math.max(newMinX, newMaxX), this.maxY, Math.max(newMinZ, newMaxZ)
         );
      }
   }
}
