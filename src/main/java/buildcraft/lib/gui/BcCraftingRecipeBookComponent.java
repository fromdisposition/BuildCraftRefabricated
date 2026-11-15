/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.lib.gui;

import buildcraft.lib.fabric.client.GhostSlotsAccess;
import java.util.List;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.recipebook.GhostSlots;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.gui.screens.recipebook.SearchRecipeBookCategory;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent.TabInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.recipebook.PlaceRecipeHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;

public class BcCraftingRecipeBookComponent extends RecipeBookComponent<ContainerBCTileRecipeBook<?>> {
   //? if < 1.21.11 {
   /*// initFilterButtonTextures() is abstract on 1.21.10 (the recipe-book filter button there owns its own
   // textures); 1.21.11 dropped it. BC does not show the craftable-only filter button, so this is a no-op.
   @Override
   protected void initFilterButtonTextures() {
   }
   *///?}
   private static final WidgetSprites FILTER_BUTTON_SPRITES = new WidgetSprites(
      Identifier.withDefaultNamespace("recipe_book/filter_enabled"),
      Identifier.withDefaultNamespace("recipe_book/filter_disabled"),
      Identifier.withDefaultNamespace("recipe_book/filter_enabled_highlighted"),
      Identifier.withDefaultNamespace("recipe_book/filter_disabled_highlighted")
   );
   private static final Component ONLY_CRAFTABLES_TOOLTIP = Component.translatable("gui.recipebook.toggleRecipes.craftable");
   private static final List<TabInfo> TABS = List.of(
      new TabInfo(SearchRecipeBookCategory.CRAFTING),
      new TabInfo(Items.IRON_AXE, Items.GOLDEN_SWORD, RecipeBookCategories.CRAFTING_EQUIPMENT),
      new TabInfo(Items.BRICKS, RecipeBookCategories.CRAFTING_BUILDING_BLOCKS),
      new TabInfo(Items.LAVA_BUCKET, Items.APPLE, RecipeBookCategories.CRAFTING_MISC),
      new TabInfo(Items.REDSTONE, RecipeBookCategories.CRAFTING_REDSTONE)
   );

   public BcCraftingRecipeBookComponent(ContainerBCTileRecipeBook<?> menu) {
      super(menu, TABS);
   }

   //? if >= 26.4 {
   /*/^* Pre-26.4 call shape; 26.4 works out the narrow-screen flag itself. ^/
   public void init(int width, int height, net.minecraft.client.Minecraft minecraft, boolean widthTooNarrow) {
      this.init(width, height, minecraft);
   }

   /^* Pre-26.4 helper, gone from vanilla: the container's left edge with the book open or closed. ^/
   public int updateScreenPosition(int width, int imageWidth) {
      return this.isVisible() && !this.isWidthTooNarrow() ? 177 + (width - imageWidth - 200) / 2 : (width - imageWidth) / 2;
   }
   *///?}

   @Override
   protected boolean isCraftingSlot(Slot slot) {
      return (this.menu).getResultSlot() == slot || (this.menu).getInputGridSlots().contains(slot);
   }

   private boolean canDisplay(RecipeDisplay display) {
      int w = (this.menu).getGridWidth();
      int h = (this.menu).getGridHeight();

      return switch (display) {
         case ShapedCraftingRecipeDisplay shaped -> w >= shaped.width() && h >= shaped.height();
         case ShapelessCraftingRecipeDisplay shapeless -> w * h >= shapeless.ingredients().size();
         default -> false;
      };
   }

   @Override
   protected void fillGhostRecipe(GhostSlots ghostSlots, RecipeDisplay display, ContextMap context) {
      GhostSlotsAccess.setResult(ghostSlots, (this.menu).getResultSlot(), context, display.result());
      switch (display) {
         case ShapedCraftingRecipeDisplay shaped: {
            List<Slot> slots = (this.menu).getInputGridSlots();
            PlaceRecipeHelper.placeRecipe(
               (this.menu).getGridWidth(),
               (this.menu).getGridHeight(),
               shaped.width(),
               shaped.height(),
               shaped.ingredients(),
               (slotDisplay, gridIdx, x, y) -> {
                  Slot slot = slots.get(gridIdx);
                  GhostSlotsAccess.setInput(ghostSlots, slot, context, slotDisplay);
               }
            );
            break;
         }
         case ShapelessCraftingRecipeDisplay shapeless: {
            List<Slot> slots = (this.menu).getInputGridSlots();
            int count = Math.min(shapeless.ingredients().size(), slots.size());

            for (int i = 0; i < count; i++) {
               GhostSlotsAccess.setInput(ghostSlots, slots.get(i), context, shapeless.ingredients().get(i));
            }
         }
         default:
      }
   }

   //? if >= 1.21.11 {
   @Override
   //?}
   protected WidgetSprites getFilterButtonTextures() {
      return FILTER_BUTTON_SPRITES;
   }

   @Override
   protected Component getRecipeFilterName() {
      return ONLY_CRAFTABLES_TOOLTIP;
   }

   @Override
   protected void selectMatchingRecipes(RecipeCollection collection, StackedItemContents contents) {
      collection.selectRecipes(contents, this::canDisplay);
   }
}
