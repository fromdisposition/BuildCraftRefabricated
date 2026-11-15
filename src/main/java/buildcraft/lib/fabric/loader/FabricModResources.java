package buildcraft.lib.fabric.loader;

import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public final class FabricModResources {
   private FabricModResources() {
   }

   public static boolean isModLoaded(String modId) {
      return FabricLoader.getInstance().isModLoaded(modId) || "minecraft".equals(modId);
   }

   public static List<String> getModIds() {
      return FabricLoader.getInstance().getAllMods().stream().map(container -> container.getMetadata().getId()).toList();
   }

   public static List<String> getProvidedIds(String modId) {
      return FabricLoader.getInstance().getModContainer(modId).map(container -> List.copyOf(container.getMetadata().getProvides())).orElse(List.of());
   }
}
