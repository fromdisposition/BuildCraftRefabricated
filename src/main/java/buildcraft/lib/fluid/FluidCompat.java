package buildcraft.lib.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
//? if >= 26.4 {
/*import net.minecraft.core.registries.BuiltInRegistries;
*///?}

public final class FluidCompat {
   private FluidCompat() {
   }

   public static boolean same(Fluid a, Fluid b) {
      //? if >= 26.4 {
      /*return a == b;
      *///?} else {
      return a.isSame(b);
      //?}
   }

   public static boolean isWater(Fluid fluid) {
      //? if >= 26.4 {
      /*return fluid == Fluids.WATER;
      *///?} else {
      return fluid == Fluids.WATER || fluid == Fluids.FLOWING_WATER;
      //?}
   }

   public static boolean isLava(Fluid fluid) {
      //? if >= 26.4 {
      /*return fluid == Fluids.LAVA;
      *///?} else {
      return fluid == Fluids.LAVA || fluid == Fluids.FLOWING_LAVA;
      //?}
   }

   public static boolean isFalling(FluidState state) {
      //? if >= 26.4 {
      /*return state.isFalling();
      *///?} else {
      return state.getValue(FlowingFluid.FALLING);
      //?}
   }

   public static FluidState flowing(FlowingFluid fluid, int amount, boolean falling) {
      //? if >= 26.4 {
      /*return fluid.getFlowing(falling ? 8 : amount);
      *///?} else {
      return fluid.getFlowing(amount, falling);
      //?}
   }

   public static boolean canBeReplacedWith(FluidState existing, BlockGetter level, BlockPos pos, FluidState replacement, Direction direction) {
      //? if >= 26.4 {
      /*return existing.canBeReplacedWith(level, pos, replacement, direction);
      *///?} else {
      return existing.canBeReplacedWith(level, pos, replacement.getType(), direction);
      //?}
   }

   public static boolean canPlaceLiquid(LiquidBlockContainer container, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
      //? if >= 26.4 {
      /*return container.canPlaceLiquid(null, level, pos, state, fluid.defaultFluidState());
      *///?} else {
      return container.canPlaceLiquid(null, level, pos, state, fluid);
      //?}
   }

   public static Item bucket(Fluid fluid) {
      //? if >= 26.4 {
      /*return BuiltInRegistries.ITEM.getValue(fluid.getBucket());
      *///?} else {
      return fluid.getBucket();
      //?}
   }
}
