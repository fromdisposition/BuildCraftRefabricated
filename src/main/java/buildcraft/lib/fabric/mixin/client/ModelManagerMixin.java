package buildcraft.lib.fabric.mixin.client;

//? if >= 1.21.10 {
import buildcraft.fabric.client.event.ModelEvent;
import buildcraft.lib.fabric.client.FabricModelModifyHooks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.resources.model.ModelBakery.BakingResult;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.injection.At;
//?} else {
/*import buildcraft.fabric.client.event.ModelEvent;
import buildcraft.lib.fabric.client.FabricModelModifyHooks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelIdentifier;
import org.spongepowered.asm.mixin.injection.At;
*///?}
import net.minecraft.client.resources.model.ModelManager;
import org.spongepowered.asm.mixin.Mixin;

// Wraps the post-bake model map so listeners can batch-swap entries (facade, gate, lens); FacadeDeduplicator
// needs the whole block-state map at once, which Fabric's per-model AfterBakeBlock API cannot provide.
@Mixin(ModelManager.class)
public class ModelManagerMixin {
   //? if >= 1.21.10 {
   @WrapOperation(
      method = "apply(Lnet/minecraft/client/resources/model/ModelManager$ReloadState;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/ModelBakery$BakingResult;itemStackModels()Ljava/util/Map;")
   )
   private Map<Identifier, ItemModel> buildcraft$fireModifyBakingResult(BakingResult bakedModels, Operation<Map<Identifier, ItemModel>> original) {
      FabricModelModifyHooks.fire(new ModelEvent.ModifyBakingResult(bakedModels));
      return original.call(bakedModels);
   }
   //?} else {
   /*@WrapOperation(
      method = "apply(Lnet/minecraft/client/resources/model/ModelManager$ReloadState;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/ModelBakery;getBakedTopLevelModels()Ljava/util/Map;")
   )
   private Map<ModelIdentifier, BakedModel> buildcraft$fireModifyBakingResult(ModelBakery bakery, Operation<Map<ModelIdentifier, BakedModel>> original) {
      Map<ModelIdentifier, BakedModel> models = new HashMap<>(original.call(bakery));
      FabricModelModifyHooks.fire(new ModelEvent.ModifyBakingResult(models));
      return models;
   }
   *///?}
}
