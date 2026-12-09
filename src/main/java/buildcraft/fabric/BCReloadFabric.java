package buildcraft.fabric;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.EndDataPackReload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;

public final class BCReloadFabric {
   private static boolean commonInit;

   private BCReloadFabric() {
   }

   public static void initCommon() {
      if (!commonInit) {
         commonInit = true;
         ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)server -> buildcraft.energy.tile.TileEngineIron_BC8.invalidateRecipeCaches());
         ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((EndDataPackReload)(server, resourceManager, success) -> {
            if (success) {
               buildcraft.energy.tile.TileEngineIron_BC8.invalidateRecipeCaches();
            }
         });
      }
   }
}
