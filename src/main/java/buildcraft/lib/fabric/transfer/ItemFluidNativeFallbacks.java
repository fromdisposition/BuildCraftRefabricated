package buildcraft.lib.fabric.transfer;

import buildcraft.core.BCCoreItems;
import buildcraft.lib.fabric.transfer.fluid.FragileFluidContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;

public final class ItemFluidNativeFallbacks {
   private static boolean registered;

   private ItemFluidNativeFallbacks() {
   }

   public static synchronized void register() {
      if (!registered) {
         registered = true;
         FluidStorage.ITEM.registerForItems((stack, context) -> FragileFluidContainerStorage.of(context), BCCoreItems.FRAGILE_FLUID_CONTAINER);
      }
   }
}
