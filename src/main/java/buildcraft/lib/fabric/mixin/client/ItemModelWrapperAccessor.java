package buildcraft.lib.fabric.mixin.client;

import java.util.function.Supplier;
import net.minecraft.client.renderer.item.ModelRenderProperties;
//? if >= 26.1 {
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
//?} else {
/*import net.minecraft.client.renderer.item.BlockModelWrapper;
*///?}
//? if >= 1.21.11 {
import org.joml.Vector3fc;
//?} else {
/*import org.joml.Vector3f;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

//? if >= 26.1 {
@Mixin(CuboidItemModelWrapper.class)
//?} else {
/*@Mixin(BlockModelWrapper.class)
*///?}
public interface ItemModelWrapperAccessor {
   @Accessor("properties")
   ModelRenderProperties buildcraft$getProperties();

   //? if >= 1.21.11 {
   @Accessor("extents")
   Supplier<Vector3fc[]> buildcraft$getExtents();
   //?} else {
   /*@Accessor("extents")
   Supplier<Vector3f[]> buildcraft$getExtents();
   *///?}
}
