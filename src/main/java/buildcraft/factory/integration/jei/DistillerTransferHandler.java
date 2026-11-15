/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.factory.integration.jei;

import buildcraft.api.recipes.IRefineryRecipeManager;
import buildcraft.fabric.integration.jei.BCJeiRecipeTypes;
import buildcraft.factory.BCFactoryMenuTypes;
import buildcraft.factory.container.ContainerDistiller;
import buildcraft.lib.fluid.stack.FluidStack;
import buildcraft.lib.recipe.BucketRecipeTransfer;
import buildcraft.lib.recipe.RecipeTransferUtil;
import java.util.Optional;
import javax.annotation.Nullable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class DistillerTransferHandler implements IRecipeTransferHandler<ContainerDistiller, IRefineryRecipeManager.IDistillationRecipe> {
   private final IRecipeTransferHandlerHelper helper;

   public DistillerTransferHandler(IRecipeTransferHandlerHelper helper) {
      this.helper = helper;
   }

   @Override
   public Class<? extends ContainerDistiller> getContainerClass() {
      return ContainerDistiller.class;
   }

   @Override
   public Optional<MenuType<ContainerDistiller>> getMenuType() {
      return Optional.of(BCFactoryMenuTypes.DISTILLER);
   }

   @Override
   public mezz.jei.api.recipe.types.IRecipeType<IRefineryRecipeManager.IDistillationRecipe> getRecipeType() {
      return BCJeiRecipeTypes.DISTILLER;
   }

   @Nullable
   @Override
   @SuppressWarnings("removal")
   public IRecipeTransferError transferRecipe(
      ContainerDistiller container,
      IRefineryRecipeManager.IDistillationRecipe recipe,
      IRecipeSlotsView recipeSlots,
      Player player,
      boolean maxTransfer,
      boolean doTransfer
   ) {
      FluidStack in = recipe.in();
      Item bucket = in != null && !in.isEmpty() ? buildcraft.lib.fluid.FluidCompat.bucket(in.getFluid()) : Items.AIR;
      if (bucket != Items.AIR && RecipeTransferUtil.countMatching(player.getInventory(), new ItemStack(bucket)) >= 1) {
         if (doTransfer) {
            BucketRecipeTransfer.sendSingle(container, 0, bucket);
         }

         return null;
      } else {
         return this.helper.createUserErrorWithTooltip(Component.translatable("gui.jei.transfer.buildcraft.missing"));
      }
   }
}
