/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.factory.integration.jei;

import buildcraft.factory.recipe.HeatExchangerRecipePair;

import buildcraft.fabric.integration.jei.BCJeiRecipeTypes;
import buildcraft.factory.BCFactoryMenuTypes;
import buildcraft.factory.container.ContainerHeatExchange;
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
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class HeatExchangerTransferHandler implements IRecipeTransferHandler<ContainerHeatExchange, HeatExchangerRecipePair> {
   private final IRecipeTransferHandlerHelper helper;

   public HeatExchangerTransferHandler(IRecipeTransferHandlerHelper helper) {
      this.helper = helper;
   }

   @Override
   public Class<? extends ContainerHeatExchange> getContainerClass() {
      return ContainerHeatExchange.class;
   }

   @Override
   public Optional<MenuType<ContainerHeatExchange>> getMenuType() {
      return Optional.of(BCFactoryMenuTypes.HEAT_EXCHANGE);
   }

   @Override
   public mezz.jei.api.recipe.types.IRecipeType<HeatExchangerRecipePair> getRecipeType() {
      return BCJeiRecipeTypes.HEAT_EXCHANGER;
   }

   @Nullable
   @Override
   @SuppressWarnings("removal")
   public IRecipeTransferError transferRecipe(
      ContainerHeatExchange container, HeatExchangerRecipePair pair, IRecipeSlotsView recipeSlots, Player player, boolean maxTransfer, boolean doTransfer
   ) {
      Item slot0Bucket = bucketOf(pair.coolable().in());
      Item slot1Bucket = bucketOf(pair.heatable().in());
      if (slot0Bucket != Items.AIR && slot1Bucket != Items.AIR) {
         Inventory inv = player.getInventory();
         if (slot0Bucket == slot1Bucket) {
            if (RecipeTransferUtil.countMatching(inv, new ItemStack(slot0Bucket)) < 2) {
               return this.missing();
            }
         } else if (RecipeTransferUtil.countMatching(inv, new ItemStack(slot0Bucket)) < 1 || RecipeTransferUtil.countMatching(inv, new ItemStack(slot1Bucket)) < 1) {
            return this.missing();
         }

         if (doTransfer) {
            BucketRecipeTransfer.sendPair(container, 0, slot0Bucket, 1, slot1Bucket);
         }

         return null;
      } else {
         return this.missing();
      }
   }

   private static Item bucketOf(FluidStack fluid) {
      return fluid != null && !fluid.isEmpty() ? buildcraft.lib.fluid.FluidCompat.bucket(fluid.getFluid()) : Items.AIR;
   }

   private IRecipeTransferError missing() {
      return this.helper.createUserErrorWithTooltip(Component.translatable("gui.jei.transfer.buildcraft.missing"));
   }
}
