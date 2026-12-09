package buildcraft.lib.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;

@Environment(EnvType.CLIENT)
@SuppressWarnings({"unchecked", "rawtypes"})
public final class BCClientRegistries {
   public static final WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> MENU_SCREEN =
      (WritableRegistry) BuiltInClientRegistries.MENU_SCREEN;
   public static final WritableRegistry<BlockEntityRendererProvider<?, ?>> BLOCK_ENTITY_RENDERER =
      (WritableRegistry) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER;
   public static final Registry<EntityRendererProvider<?>> ENTITY_RENDERER = BuiltInClientRegistries.ENTITY_RENDERER;

   private BCClientRegistries() {
   }
}
