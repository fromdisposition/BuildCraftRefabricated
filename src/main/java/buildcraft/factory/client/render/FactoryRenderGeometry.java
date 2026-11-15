/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.factory.client.render;

import buildcraft.api.properties.BuildCraftProperties;
import buildcraft.factory.BCFactoryBlocks;
import buildcraft.factory.block.BlockHeatExchange;
import buildcraft.factory.tile.TileDistiller;
import buildcraft.factory.tile.TileHeatExchange;
import buildcraft.factory.tile.TileMiningWell;
import buildcraft.factory.tile.TilePump;
import buildcraft.factory.tile.TileTank;
import buildcraft.lib.client.fluid.BcFluidAppearance;
import buildcraft.lib.client.fluid.BcFluidAppearanceCache;
import buildcraft.lib.client.fluid.BcFluidBerHelper;
import buildcraft.lib.client.fluid.BcFluidBoxQuads;
import buildcraft.lib.client.fluid.BcFluidRenderLookup;
import buildcraft.lib.client.fluid.BcFluidTankRenderer;
import buildcraft.lib.client.render.BCLibRenderTypes;
import buildcraft.lib.client.render.GeometrySink;
import buildcraft.lib.client.render.tile.LedRenderUtil;
import buildcraft.lib.client.render.tile.RenderPartCube;
import buildcraft.lib.client.texture.BcTextureAtlases;
import buildcraft.lib.fluid.identity.FluidIdentity;
import buildcraft.lib.fluid.registry.FluidSmoother;
import buildcraft.lib.fluid.stack.FluidStack;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class FactoryRenderGeometry {
   private FactoryRenderGeometry() {
   }

   public static void extractTank(TileTank tile, TankRenderState state, float partialTick) {
      state.hasFluid = false;
      Level level = tile.getLevel();
      if (level == null) {
         return;
      }

      FluidSmoother.FluidStackInterp interp = tile.smoothedTank.getFluidForRender(partialTick);
      if (interp == null) {
         return;
      }

      FluidStack fluid = interp.fluid();
      double amount = interp.amount();
      int capacity = tile.smoothedTank.getCapacity();
      if (amount <= 0.0 || capacity <= 0) {
         return;
      }

      BcFluidAppearance appearance = BcFluidAppearanceCache.get(fluid);
      if (appearance == null) {
         return;
      }

      boolean connectedDown = isConnectedFluid(tile, Direction.DOWN);
      boolean connectedUp = isConnectedFluid(tile, Direction.UP);
      float fillRatio = (float)(amount / capacity);
      state.hasFluid = true;
      state.appearance = appearance;
      state.fluid = fluid;
      state.amount = amount;
      state.capacity = capacity;
      state.minY = connectedDown ? 0.0F : 0.01F;
      state.maxYFull = connectedUp ? 0.99999F : 0.99F;
      state.renderTop = !connectedUp || fillRatio < 1.0F;
      state.renderBottom = !connectedDown;
   }

   public static void renderTank(TankRenderState state, PoseStack poseStack, GeometrySink sink, int light) {
      if (!state.hasFluid || state.appearance == null) {
         return;
      }

      poseStack.pushPose();
      sink.submit(poseStack, BcFluidAppearanceCache.renderType(state.appearance), (pose, buffer) -> BcFluidTankRenderer.renderFilledBox(
         pose, buffer, state.appearance.sprite(), 0.135F, state.minY, 0.135F, 0.865F, state.maxYFull, 0.865F,
         state.fluid, state.amount, state.capacity, state.renderTop, state.renderBottom, light, OverlayTexture.NO_OVERLAY
      ));
      poseStack.popPose();
   }

   private static boolean isConnectedFluid(TileTank tile, Direction direction) {
      if (tile.getLevel() == null) {
         return false;
      }

      BlockPos neighborPos = tile.getBlockPos().relative(direction);
      if (tile.getLevel().getBlockEntity(neighborPos) instanceof TileTank otherTank) {
         if (!TileTank.canTanksConnect(tile, otherTank, direction)) {
            return false;
         }

         FluidStack otherFluid = otherTank.fluidTank.getFluidStack();
         FluidStack thisFluid = tile.fluidTank.getFluidStack();
         if (!otherFluid.isEmpty() && !thisFluid.isEmpty()) {
            if (!FluidIdentity.areEquivalentFluidStacks(thisFluid.copyWithAmount(1), otherFluid.copyWithAmount(1))) {
               return false;
            }

            Direction checkDir = FluidVariantAttributes.isLighterThanAir(FluidVariant.of(thisFluid.getFluid())) ? direction.getOpposite() : direction;
            return otherTank.fluidTank.getAmountMb() >= otherTank.fluidTank.getCapacityMb() || checkDir == Direction.UP;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static final Identifier[] DISTILLER_POWER_TEXTURES = new Identifier[]{
      Identifier.parse("buildcraftfactory:block/distiller/power_sprite_a"),
      Identifier.parse("buildcraftfactory:block/distiller/power_sprite_a"),
      Identifier.parse("buildcraftfactory:block/distiller/power_sprite_b"),
      Identifier.parse("buildcraftfactory:block/distiller/power_sprite_b"),
      Identifier.parse("buildcraftfactory:block/distiller/power_sprite_c"),
      Identifier.parse("buildcraftfactory:block/distiller/power_sprite_c"),
      Identifier.parse("buildcraftfactory:block/distiller/power_sprite_d")
   };
   private static final boolean[] POWER_TOP_HALF = new boolean[]{true, false, true, false, true, false, true};
   private static final Map<Direction, DistillerSizes> DISTILLER_SIZES = new EnumMap<>(Direction.class);

   static {
      DistillerSizes sizes = new DistillerSizes(
         new BcFluidBerHelper.TankBounds(0.0F, 0.0F, 4.0F, 8.0F, 16.0F, 12.0F),
         new BcFluidBerHelper.TankBounds(8.0F, 8.0F, 0.0F, 16.0F, 16.0F, 16.0F),
         new BcFluidBerHelper.TankBounds(8.0F, 0.0F, 0.0F, 16.0F, 8.0F, 16.0F),
         new PowerCubeBounds(0.0F, 12.0F, 8.0F, 4.0F, 4.0F),
         new PowerCubeBounds(0.0F, 0.0F, 8.0F, 4.0F, 4.0F)
      );
      Direction face = Direction.WEST;

      for (int i = 0; i < 4; i++) {
         DISTILLER_SIZES.put(face, sizes);
         face = face.getClockWise();
         sizes = sizes.rotateY();
      }
   }

   public static void extractDistiller(TileDistiller tile, DistillerRenderState state, float partialTick) {
      state.partialTick = partialTick;
      BlockState blockState = tile.getBlockState();
      state.facing = blockState.getValue(BlockStateProperties.HORIZONTAL_FACING);
      state.sizes = DISTILLER_SIZES.get(state.facing);
      state.fluidIn = DistillerFluidSnapshot.from(tile.getSmoothIn(), partialTick);
      state.fluidGasOut = DistillerFluidSnapshot.from(tile.getSmoothGasOut(), partialTick);
      state.fluidLiquidOut = DistillerFluidSnapshot.from(tile.getSmoothLiquidOut(), partialTick);
      double prevAnim = tile.getPrevAnimState();
      double curAnim = tile.getAnimState();
      double animState = prevAnim + (curAnim - prevAnim) * partialTick;
      double powerAvg = tile.getPowerAvgVisual();
      double stMod1 = animState - Math.floor(animState);
      state.powerY1 = (float)(1.0 - Math.abs(stMod1 - 0.5) * 2.0);
      double st2 = animState <= 0.5 ? 0.0 : animState - 0.5;
      double st2Mod1 = st2 - Math.floor(st2);
      state.powerY2 = (float)(1.0 - Math.abs(st2Mod1 - 0.5) * 2.0);
      if (powerAvg <= 0.0) {
         state.powerTexIndex = 0;
      } else {
         double frac = Math.min(1.0, powerAvg / TileDistiller.MAX_MJ_PER_TICK);
         state.powerTexIndex = Math.max(1, Math.min(6, (int)Math.ceil(frac * 6.0 + 0.35)));
      }

      state.powerTopHalf = POWER_TOP_HALF[state.powerTexIndex];
   }

   public static void renderDistiller(DistillerRenderState state, TextureAtlasSprite[] powerSprites, PoseStack poseStack, GeometrySink sink, int light) {
      DistillerSizes sizes = state.sizes;
      if (sizes == null) {
         return;
      }

      poseStack.pushPose();
      renderDistillerFluid(state.fluidIn, sizes.tankIn, poseStack, sink, light);
      renderDistillerFluid(state.fluidGasOut, sizes.tankGasOut, poseStack, sink, light);
      renderDistillerFluid(state.fluidLiquidOut, sizes.tankLiquidOut, poseStack, sink, light);
      TextureAtlasSprite sprite = powerSprites[state.powerTexIndex];
      boolean topHalf = state.powerTopHalf;
      int overlay = OverlayTexture.NO_OVERLAY;
      sink.submit(poseStack, BCLibRenderTypes.entityCutout(BcTextureAtlases.BLOCKS_TEXTURE), (pose, buffer) -> {
         renderPowerCube(pose, buffer, sprite, topHalf, sizes.powerRight, state.powerY1, light, overlay);
         renderPowerCube(pose, buffer, sprite, topHalf, sizes.powerLeft, state.powerY2, light, overlay);
      });
      poseStack.popPose();
   }

   private static void renderDistillerFluid(
      @Nullable DistillerFluidSnapshot snapshot, BcFluidBerHelper.TankBounds bounds, PoseStack poseStack, GeometrySink sink, int light
   ) {
      if (snapshot != null) {
         BcFluidBerHelper.renderTankBox(bounds, snapshot.appearance(), snapshot.fluid(), snapshot.amount(), snapshot.capacity(), poseStack, sink, light);
      }
   }

   private static void renderPowerCube(
      Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite, boolean topHalf, PowerCubeBounds pcb, float yFraction, int light, int overlay
   ) {
      float cubeMinY = yFraction * 12.0F / 16.0F;
      float cubeMaxY = cubeMinY + 0.25F;
      float minX = pcb.minX / 16.0F;
      float maxX = (pcb.minX + pcb.sizeX) / 16.0F;
      float minZ = pcb.minZ / 16.0F;
      float maxZ = (pcb.minZ + pcb.sizeZ) / 16.0F;
      float sprU0 = sprite.getU0();
      float sprU1 = sprite.getU1();
      float sprV0 = sprite.getV0();
      float sprV1 = sprite.getV1();
      float sprURange = sprU1 - sprU0;
      float sprVRange = sprV1 - sprV0;
      float vBase = topHalf ? 0.0F : 0.5F;
      float sideV0 = sprV0 + sprVRange * (vBase + 0.25F);
      float sideV1 = sprV0 + sprVRange * (vBase + 0.5F);
      float nsU0;
      float nsU1;
      if (pcb.sizeX >= 8.0F) {
         nsU0 = sprU0 + sprURange * 0.25F;
         nsU1 = sprU0 + sprURange * 0.75F;
      } else {
         nsU0 = sprU0 + sprURange * 0.0F;
         nsU1 = sprU0 + sprURange * 0.25F;
      }

      float ewU0;
      float ewU1;
      if (pcb.sizeZ >= 8.0F) {
         ewU0 = sprU0 + sprURange * 0.25F;
         ewU1 = sprU0 + sprURange * 0.75F;
      } else {
         ewU0 = sprU0 + sprURange * 0.0F;
         ewU1 = sprU0 + sprURange * 0.25F;
      }

      float udU0 = sprU0 + sprURange * 0.25F;
      float udU1 = sprU0 + sprURange * 0.75F;
      float udV0 = sprV0 + sprVRange * (vBase + 0.0F);
      float udV1 = sprV0 + sprVRange * (vBase + 0.25F);
      quadUV(
         pose, buffer, minX, cubeMaxY, minZ, maxX, cubeMaxY, minZ, maxX, cubeMinY, minZ, minX, cubeMinY, minZ,
         0.0F, 0.0F, -1.0F, light, overlay, nsU0, sideV0, nsU1, sideV0, nsU1, sideV1, nsU0, sideV1
      );
      quadUV(
         pose, buffer, minX, cubeMinY, maxZ, maxX, cubeMinY, maxZ, maxX, cubeMaxY, maxZ, minX, cubeMaxY, maxZ,
         0.0F, 0.0F, 1.0F, light, overlay, nsU0, sideV1, nsU1, sideV1, nsU1, sideV0, nsU0, sideV0
      );
      quadUV(
         pose, buffer, minX, cubeMinY, minZ, minX, cubeMinY, maxZ, minX, cubeMaxY, maxZ, minX, cubeMaxY, minZ,
         -1.0F, 0.0F, 0.0F, light, overlay, ewU0, sideV1, ewU1, sideV1, ewU1, sideV0, ewU0, sideV0
      );
      quadUV(
         pose, buffer, maxX, cubeMaxY, minZ, maxX, cubeMaxY, maxZ, maxX, cubeMinY, maxZ, maxX, cubeMinY, minZ,
         1.0F, 0.0F, 0.0F, light, overlay, ewU0, sideV0, ewU1, sideV0, ewU1, sideV1, ewU0, sideV1
      );
      boolean rotated = pcb.sizeX < pcb.sizeZ;
      if (!rotated) {
         quadUV(
            pose, buffer, minX, cubeMaxY, maxZ, maxX, cubeMaxY, maxZ, maxX, cubeMaxY, minZ, minX, cubeMaxY, minZ,
            0.0F, 1.0F, 0.0F, light, overlay, udU0, udV1, udU1, udV1, udU1, udV0, udU0, udV0
         );
      } else {
         quadUV(
            pose, buffer, minX, cubeMaxY, maxZ, maxX, cubeMaxY, maxZ, maxX, cubeMaxY, minZ, minX, cubeMaxY, minZ,
            0.0F, 1.0F, 0.0F, light, overlay, udU0, udV0, udU0, udV1, udU1, udV1, udU1, udV0
         );
      }

      if (!rotated) {
         quadUV(
            pose, buffer, minX, cubeMinY, minZ, maxX, cubeMinY, minZ, maxX, cubeMinY, maxZ, minX, cubeMinY, maxZ,
            0.0F, -1.0F, 0.0F, light, overlay, udU0, udV0, udU1, udV0, udU1, udV1, udU0, udV1
         );
      } else {
         quadUV(
            pose, buffer, minX, cubeMinY, minZ, maxX, cubeMinY, minZ, maxX, cubeMinY, maxZ, minX, cubeMinY, maxZ,
            0.0F, -1.0F, 0.0F, light, overlay, udU1, udV0, udU1, udV1, udU0, udV1, udU0, udV0
         );
      }
   }

   private static void quadUV(
      Pose pose,
      VertexConsumer builder,
      float x1, float y1, float z1,
      float x2, float y2, float z2,
      float x3, float y3, float z3,
      float x4, float y4, float z4,
      float nx, float ny, float nz,
      int light, int overlay,
      float u1, float v1, float u2, float v2, float u3, float v3, float u4, float v4
   ) {
      builder.addVertex(pose, x1, y1, z1).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
      builder.addVertex(pose, x2, y2, z2).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(u2, v2).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
      builder.addVertex(pose, x3, y3, z3).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(u3, v3).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
      builder.addVertex(pose, x4, y4, z4).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(u4, v4).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
   }

   static final class PowerCubeBounds {
      final float minX;
      final float minZ;
      final float sizeX;
      final float sizeY;
      final float sizeZ;

      PowerCubeBounds(float minX, float minZ, float sizeX, float sizeY, float sizeZ) {
         this.minX = minX;
         this.minZ = minZ;
         this.sizeX = sizeX;
         this.sizeY = sizeY;
         this.sizeZ = sizeZ;
      }

      PowerCubeBounds rotateY() {
         float newMinX = 16.0F - this.minZ - this.sizeZ;
         float newMinZ = this.minX;
         return new PowerCubeBounds(newMinX, newMinZ, this.sizeZ, this.sizeY, this.sizeX);
      }
   }

   static final class DistillerSizes {
      final BcFluidBerHelper.TankBounds tankIn;
      final BcFluidBerHelper.TankBounds tankGasOut;
      final BcFluidBerHelper.TankBounds tankLiquidOut;
      final PowerCubeBounds powerRight;
      final PowerCubeBounds powerLeft;

      DistillerSizes(
         BcFluidBerHelper.TankBounds tankIn,
         BcFluidBerHelper.TankBounds tankGasOut,
         BcFluidBerHelper.TankBounds tankLiquidOut,
         PowerCubeBounds powerRight,
         PowerCubeBounds powerLeft
      ) {
         this.tankIn = tankIn;
         this.tankGasOut = tankGasOut;
         this.tankLiquidOut = tankLiquidOut;
         this.powerRight = powerRight;
         this.powerLeft = powerLeft;
      }

      DistillerSizes rotateY() {
         return new DistillerSizes(
            this.tankIn.rotateY(), this.tankGasOut.rotateY(), this.tankLiquidOut.rotateY(), this.powerRight.rotateY(), this.powerLeft.rotateY()
         );
      }
   }

   private static final Map<Direction, HeatExchangeSides> HEAT_EXCHANGE_SIDES = new EnumMap<>(Direction.class);
   private static final BcFluidBerHelper.TankBounds HEAT_EXCHANGE_BOTTOM = new BcFluidBerHelper.TankBounds(2.0F, 0.0F, 2.0F, 14.0F, 2.0F, 14.0F);
   private static final BcFluidBerHelper.TankBounds HEAT_EXCHANGE_TOP = new BcFluidBerHelper.TankBounds(2.0F, 14.0F, 2.0F, 14.0F, 16.0F, 14.0F);

   static {
      BcFluidBerHelper.TankBounds start = new BcFluidBerHelper.TankBounds(0.0F, 4.0F, 4.0F, 2.0F, 12.0F, 12.0F);
      BcFluidBerHelper.TankBounds end = new BcFluidBerHelper.TankBounds(14.0F, 4.0F, 4.0F, 16.0F, 12.0F, 12.0F);
      HeatExchangeSides sides = new HeatExchangeSides(start, end);
      Direction face = Direction.EAST;

      for (int i = 0; i < 4; i++) {
         HEAT_EXCHANGE_SIDES.put(face, sides);
         face = face.getClockWise();
         sides = sides.rotateY();
      }
   }

   public static void extractHeatExchange(TileHeatExchange tile, HeatExchangeRenderState state, float partialTick) {
      state.partialTick = partialTick;
      state.render = false;
      if (!tile.isStart()) {
         return;
      }

      Level level = tile.getLevel();
      if (level == null) {
         return;
      }

      TileHeatExchange.ExchangeSectionStart section = (TileHeatExchange.ExchangeSectionStart)tile.getSection();
      if (section == null) {
         return;
      }

      BlockState blockState = tile.getBlockState();
      if (!(blockState.getBlock() instanceof BlockHeatExchange)) {
         return;
      }

      Direction facing = blockState.getValue(BlockHeatExchange.FACING);
      Direction face = facing.getCounterClockWise();
      if (HEAT_EXCHANGE_SIDES.get(face) == null) {
         return;
      }

      TileHeatExchange.ExchangeSectionEnd sectionEnd = section.getEndSection();
      if (sectionEnd == null) {
         for (int i = 1; i < 6; i++) {
            BlockEntity neighbor = level.getBlockEntity(tile.getBlockPos().relative(face, i));
            if (neighbor instanceof TileHeatExchange other && other.isEnd()) {
               sectionEnd = (TileHeatExchange.ExchangeSectionEnd)other.getSection();
               break;
            }

            if (!(neighbor instanceof TileHeatExchange)) {
               break;
            }
         }
      }

      state.render = true;
      state.section = section;
      state.sectionEnd = sectionEnd;
      state.face = face;
      state.middleCount = section.middleCount;
      state.progressState = section.getProgressState();
      state.progress = section.getProgress(partialTick);
      state.endDiff = sectionEnd != null ? sectionEnd.getTile().getBlockPos().subtract(tile.getBlockPos()) : BlockPos.ZERO;
      state.coolantFluid = sectionEnd != null ? sectionEnd.smoothedTankInput.getFluid() : FluidStack.EMPTY;
      state.heatantFluid = section.smoothedTankInput.getFluid();
   }

   public static void renderHeatExchange(HeatExchangeRenderState state, PoseStack poseStack, GeometrySink sink, int light) {
      if (!state.render || state.section == null) {
         return;
      }

      HeatExchangeSides sideTank = HEAT_EXCHANGE_SIDES.get(state.face);
      if (sideTank == null) {
         return;
      }

      TileHeatExchange.ExchangeSectionStart section = state.section;
      TileHeatExchange.ExchangeSectionEnd sectionEnd = state.sectionEnd;
      poseStack.pushPose();
      float partialTicks = state.partialTick;
      BcFluidBerHelper.renderSmoothedFluid(section.smoothedTankInput, HEAT_EXCHANGE_BOTTOM, poseStack, sink, light, partialTicks);
      BcFluidBerHelper.renderSmoothedFluid(section.smoothedTankOutput, sideTank.start, poseStack, sink, light, partialTicks);
      if (sectionEnd != null) {
         BlockPos diff = state.endDiff;
         poseStack.translate(diff.getX(), diff.getY(), diff.getZ());
         BcFluidBerHelper.renderSmoothedFluid(sectionEnd.smoothedTankOutput, HEAT_EXCHANGE_TOP, poseStack, sink, light, partialTicks);
         BcFluidBerHelper.renderSmoothedFluid(sectionEnd.smoothedTankInput, sideTank.end, poseStack, sink, light, partialTicks);
         poseStack.translate(-diff.getX(), -diff.getY(), -diff.getZ());
      }

      int middles = state.middleCount;
      if (middles > 0 && sectionEnd != null && state.progress > 0.0) {
         double length = middles + 2 - 0.25 - 0.02;
         double p0 = 0.135;
         double p1 = p0 + length - 0.01;
         double progressStart = p0;
         double progressEnd = p0 + length * state.progress;
         boolean flip = state.progressState == TileHeatExchange.EnumProgressState.PREPARING;
         flip ^= state.face.getAxisDirection() == AxisDirection.NEGATIVE;
         if (flip) {
            progressStart = p1 - length * state.progress;
            progressEnd = p1;
         }

         BlockPos diff = BlockPos.ZERO;
         if (state.face.getAxisDirection() == AxisDirection.NEGATIVE) {
            diff = diff.relative(state.face, middles + 1);
         }

         double otherStart = flip ? p0 : p1 - length * state.progress;
         double otherEnd = flip ? p0 + length * state.progress : p1;
         Vec3 vDiff = Vec3.atLowerCornerOf(diff);
         FluidStack coolantFluid = state.coolantFluid;
         FluidStack heatantFluid = state.heatantFluid;
         if (!coolantFluid.isEmpty()) {
            renderFlow(vDiff, state.face, poseStack, sink, progressStart + 0.01, progressEnd - 0.01, coolantFluid, 4, partialTicks, light);
         }

         if (!heatantFluid.isEmpty()) {
            renderFlow(vDiff, state.face.getOpposite(), poseStack, sink, otherStart, otherEnd, heatantFluid, 2, partialTicks, light);
         }
      }

      poseStack.popPose();
   }

   private static void renderFlow(
      Vec3 diff, Direction face, PoseStack poseStack, GeometrySink sink, double s, double e, FluidStack fluid, int point, float partialTicks, int light
   ) {
      if (fluid.isEmpty()) {
         return;
      }

      BcFluidAppearance appearance = BcFluidAppearanceCache.get(fluid);
      if (appearance == null) {
         return;
      }

      TextureAtlasSprite sprite = appearance.sprite();
      float[] rgba = BcFluidRenderLookup.vertexRgba(fluid);
      float r = rgba[0];
      float g = rgba[1];
      float b = rgba[2];
      float a = rgba[3];
      int overlay = OverlayTexture.NO_OVERLAY;
      Level level = Minecraft.getInstance().level;
      double tickTime = level != null ? level.getGameTime() : 0.0;
      double offset = (tickTime + partialTicks) % 31.0 / 31.0;
      Direction renderFace = face;
      if (face.getAxisDirection() == AxisDirection.NEGATIVE) {
         offset = -offset;
         renderFace = face.getOpposite();
      }

      Vec3 dirVec = Vec3.atLowerCornerOf(renderFace.getUnitVec3i());
      double ds = (point + 0.1) / 16.0;
      float minCross = (float)ds;
      float maxCross = (float)(1.0 - ds);
      diff = diff.subtract(dirVec.scale(offset));
      s += offset;
      e += offset;
      if (s < 0.0) {
         s++;
         e++;
         diff = diff.subtract(dirVec);
      }

      Vec3 flowDiff = diff;
      double flowS = s;
      double flowE = e;
      Direction finalRenderFace = renderFace;
      sink.submit(poseStack, BcFluidAppearanceCache.renderType(appearance), (basePose, buffer) -> {
         Vec3 segmentDiff = flowDiff;

         for (int i = 0; i <= flowE; i++) {
            if (i < flowS - 1.0) {
               segmentDiff = segmentDiff.add(dirVec);
               continue;
            }

            Pose pose = basePose.copy();
            pose.pose().translate((float)segmentDiff.x, (float)segmentDiff.y, (float)segmentDiff.z);
            segmentDiff = segmentDiff.add(dirVec);
            double s1 = flowS < i ? 0.0 : flowS % 1.0;
            double e1 = flowE > i + 1 ? 1.0 : flowE % 1.0;
            float flowMinX = minCross;
            float flowMaxX = maxCross;
            float flowMinY = minCross;
            float flowMaxY = maxCross;
            float flowMinZ = minCross;
            float flowMaxZ = maxCross;
            switch (finalRenderFace.getAxis()) {
               case X:
                  flowMinX = (float)s1;
                  flowMaxX = (float)e1;
                  break;
               case Y:
                  flowMinY = (float)s1;
                  flowMaxY = (float)e1;
                  break;
               case Z:
                  flowMinZ = (float)s1;
                  flowMaxZ = (float)e1;
            }

            boolean[] sides = new boolean[6];
            Arrays.fill(sides, true);
            if (flowS < i) {
               sides[finalRenderFace.getOpposite().ordinal()] = false;
            }

            if (flowE > i + 1) {
               sides[finalRenderFace.ordinal()] = false;
            }

            if (sides[Direction.NORTH.ordinal()]) {
               BcFluidBoxQuads.emitNormalQuad(
                  pose, buffer, sprite, flowMinX, flowMaxY, flowMinZ, flowMaxX, flowMaxY, flowMinZ, flowMaxX, flowMinY, flowMinZ, flowMinX, flowMinY, flowMinZ,
                  0.0F, 0.0F, -1.0F, r, g, b, a, light, overlay
               );
            }

            if (sides[Direction.SOUTH.ordinal()]) {
               BcFluidBoxQuads.emitNormalQuad(
                  pose, buffer, sprite, flowMinX, flowMinY, flowMaxZ, flowMaxX, flowMinY, flowMaxZ, flowMaxX, flowMaxY, flowMaxZ, flowMinX, flowMaxY, flowMaxZ,
                  0.0F, 0.0F, 1.0F, r, g, b, a, light, overlay
               );
            }

            if (sides[Direction.WEST.ordinal()]) {
               BcFluidBoxQuads.emitNormalQuad(
                  pose, buffer, sprite, flowMinX, flowMinY, flowMinZ, flowMinX, flowMinY, flowMaxZ, flowMinX, flowMaxY, flowMaxZ, flowMinX, flowMaxY, flowMinZ,
                  -1.0F, 0.0F, 0.0F, r, g, b, a, light, overlay
               );
            }

            if (sides[Direction.EAST.ordinal()]) {
               BcFluidBoxQuads.emitNormalQuad(
                  pose, buffer, sprite, flowMaxX, flowMaxY, flowMinZ, flowMaxX, flowMaxY, flowMaxZ, flowMaxX, flowMinY, flowMaxZ, flowMaxX, flowMinY, flowMinZ,
                  1.0F, 0.0F, 0.0F, r, g, b, a, light, overlay
               );
            }

            if (sides[Direction.UP.ordinal()]) {
               BcFluidBoxQuads.emitHorizontal(pose, buffer, sprite, flowMinX, flowMaxX, flowMaxZ, flowMinZ, flowMaxY, 0.0F, 1.0F, 0.0F, r, g, b, a, light, overlay);
            }

            if (sides[Direction.DOWN.ordinal()]) {
               BcFluidBoxQuads.emitHorizontal(pose, buffer, sprite, flowMinX, flowMaxX, flowMaxZ, flowMinZ, flowMinY, 0.0F, -1.0F, 0.0F, r, g, b, a, light, overlay);
            }
         }
      });
   }

   static final class HeatExchangeSides {
      final BcFluidBerHelper.TankBounds start;
      final BcFluidBerHelper.TankBounds end;

      HeatExchangeSides(BcFluidBerHelper.TankBounds start, BcFluidBerHelper.TankBounds end) {
         this.start = start;
         this.end = end;
      }

      HeatExchangeSides rotateY() {
         return new HeatExchangeSides(this.start.rotateY(), this.end.rotateY());
      }
   }

   private static final RenderPartCube[] PUMP_LED_POWER = new RenderPartCube[4];
   private static final RenderPartCube[] PUMP_LED_STATUS = new RenderPartCube[4];
   private static final RenderPartCube[] MINING_WELL_LED_POWER = new RenderPartCube[4];
   private static final RenderPartCube[] MINING_WELL_LED_STATUS = new RenderPartCube[4];

   static {
      for (int i = 0; i < 4; i++) {
         Direction face = Direction.from2DDataValue(i);
         PUMP_LED_POWER[i] = new RenderPartCube();
         PUMP_LED_STATUS[i] = new RenderPartCube();
         LedRenderUtil.setFacePosition(PUMP_LED_POWER[i], face, 0.025, 0.09375, 0.84375);
         LedRenderUtil.setFacePosition(PUMP_LED_STATUS[i], face, 0.025, 0.21875, 0.84375);
         MINING_WELL_LED_POWER[i] = new RenderPartCube();
         MINING_WELL_LED_STATUS[i] = new RenderPartCube();
         LedRenderUtil.setFacePosition(MINING_WELL_LED_POWER[i], face, 0.0125, 0.15625, 0.34375);
         LedRenderUtil.setFacePosition(MINING_WELL_LED_STATUS[i], face, 0.0125, 0.28125, 0.34375);
      }
   }

   public static void extractPump(TilePump tile, PumpRenderState state, float partialTick) {
      float percentFilled = tile.getPercentFilledForRender();
      state.powerColour = LedRenderUtil.energyColour(percentFilled);
      boolean working = tile.hasWork();
      state.statusColour = LedRenderUtil.stateColour(working, !tile.isComplete() && !working);
      state.shaftLength = tile.getLength(partialTick);
   }

   public static void renderPump(PumpRenderState state, BlockPos pos, TextureAtlasSprite shaftSprite, PoseStack poseStack, GeometrySink sink) {
      poseStack.pushPose();

      for (int i = 0; i < 4; i++) {
         Direction skipFace = Direction.from2DDataValue(i).getOpposite();
         LedRenderUtil.submit(poseStack, sink, PUMP_LED_POWER[i], skipFace, state.powerColour);
         LedRenderUtil.submit(poseStack, sink, PUMP_LED_STATUS[i], skipFace, state.statusColour);
      }

      renderShaft(state.shaftLength, pos, shaftSprite, poseStack, sink);
      poseStack.popPose();
   }

   public static void extractMiningWell(TileMiningWell tile, MiningWellRenderState state, float partialTick) {
      BlockState blockState = tile.getBlockState();
      state.facing = blockState.is(BCFactoryBlocks.MINING_WELL) ? blockState.getValue(BuildCraftProperties.BLOCK_FACING) : Direction.NORTH;
      float percentFilled = tile.getPercentFilledForRender();
      state.powerColour = LedRenderUtil.energyColour(percentFilled);
      boolean working = tile.hasWork();
      state.statusColour = LedRenderUtil.stateColour(working, !tile.isComplete() && !working);
      state.shaftLength = tile.getLength(partialTick);
   }

   public static void renderMiningWell(MiningWellRenderState state, BlockPos pos, TextureAtlasSprite shaftSprite, PoseStack poseStack, GeometrySink sink) {
      poseStack.pushPose();
      int i = state.facing.get2DDataValue();
      Direction skipFace = state.facing.getOpposite();
      LedRenderUtil.submit(poseStack, sink, MINING_WELL_LED_POWER[i], skipFace, state.powerColour);
      LedRenderUtil.submit(poseStack, sink, MINING_WELL_LED_STATUS[i], skipFace, state.statusColour);
      renderShaft(state.shaftLength, pos, shaftSprite, poseStack, sink);
      poseStack.popPose();
   }

   private static void renderShaft(double shaftLength, BlockPos pos, TextureAtlasSprite shaftSprite, PoseStack poseStack, GeometrySink sink) {
      if (shaftLength > 0.0) {
         sink.submit(poseStack, BCLibRenderTypes.entityTranslucent(BcTextureAtlases.BLOCKS_TEXTURE), (pose, buffer) -> MinerShaftBer.renderShaft(
            pose, buffer, pos, shaftSprite, (float)shaftLength
         ));
      }
   }
}
