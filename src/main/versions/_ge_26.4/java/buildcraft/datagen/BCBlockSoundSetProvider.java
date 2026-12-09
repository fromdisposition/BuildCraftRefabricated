package buildcraft.datagen;

import buildcraft.factory.block.BlockWaterGel;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

public final class BCBlockSoundSetProvider implements DataProvider {
   private final PackOutput.PathProvider pathProvider;

   public BCBlockSoundSetProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
      this.pathProvider = output.createPathProvider(PackOutput.Target.DATA_PACK, "block_sound_set");
   }

   @Override
   public CompletableFuture<?> run(CachedOutput cache) {
      List<CompletableFuture<?>> futures = new ArrayList<>();
      for (BlockWaterGel.GelStage stage : BlockWaterGel.GelStage.VALUES) {
         JsonObject json = new JsonObject();
         json.addProperty("volume", 1.0F);
         json.addProperty("pitch", stage.soundPitch);
         for (String kind : new String[] {"break", "step", "place", "hit", "fall"}) {
            json.addProperty(kind + "_sound", "minecraft:block.slime_block." + kind);
         }
         futures.add(DataProvider.saveStable(cache, json, this.pathProvider.json(stage.soundSet.identifier())));
      }
      return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
   }

   @Override
   public String getName() {
      return "BuildCraft Block Sound Sets";
   }
}
