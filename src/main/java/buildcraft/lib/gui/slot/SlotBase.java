/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.lib.gui.slot;

import buildcraft.lib.tile.ItemHandlerSimple;
import javax.annotation.Nonnull;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class SlotBase extends Slot {
   public final int handlerIndex;
   public final ItemHandlerSimple itemHandler;

   public SlotBase(ItemHandlerSimple itemHandler, int slotIndex, int posX, int posY) {
      //? if >= 26.4 {
      /*super(new SlotBase.DummyContainer(itemHandler), slotIndex, posX, posY, Slot.Section.CONTAINER);
      *///?} else {
      super(new SlotBase.DummyContainer(itemHandler), slotIndex, posX, posY);
      //?}
      this.handlerIndex = slotIndex;
      this.itemHandler = itemHandler;
   }

   public boolean canShift() {
      return true;
   }

   @Override
   public boolean mayPlace(@Nonnull ItemStack stack) {
      return stack.isEmpty() ? false : this.itemHandler.canSet(this.handlerIndex, stack);
   }

   @Nonnull
   @Override
   public ItemStack getItem() {
      return this.itemHandler.getStackInSlot(this.handlerIndex);
   }

   @Override
   public void set(@Nonnull ItemStack stack) {
      this.itemHandler.setStackInSlot(this.handlerIndex, stack);
      super.setChanged();
   }

   @Override
   public void setChanged() {
      super.setChanged();
      // The handler's stack may have been modified in place (e.g. shift-click partial moves), so notify its owner.
      this.itemHandler.notifySlotChanged(this.handlerIndex);
   }

   @Override
   public int getMaxStackSize() {
      return this.itemHandler.getSlotLimit(this.handlerIndex);
   }

   @Override
   public int getMaxStackSize(@Nonnull ItemStack stack) {
      int slotLimit = this.itemHandler.getSlotLimit(this.handlerIndex);
      return Math.min(slotLimit, stack.getMaxStackSize());
   }

   @Nonnull
   @Override
   public ItemStack remove(int amount) {
      return this.itemHandler.extractItem(this.handlerIndex, amount, false);
   }

   private static class DummyContainer implements Container {
      private final ItemHandlerSimple handler;

      public DummyContainer(ItemHandlerSimple handler) {
         this.handler = handler;
      }

      @Override
      public int getContainerSize() {
         return this.handler.size();
      }

      @Override
      public boolean isEmpty() {
         return false;
      }

      @Override
      public ItemStack getItem(int index) {
         return this.handler.getStackInSlot(index);
      }

      @Override
      public ItemStack removeItem(int index, int count) {
         return ItemStack.EMPTY;
      }

      @Override
      public ItemStack removeItemNoUpdate(int index) {
         return ItemStack.EMPTY;
      }

      @Override
      public void setItem(int index, ItemStack stack) {
      }

      @Override
      public void setChanged() {
      }

      @Override
      public boolean stillValid(Player player) {
         return true;
      }

      @Override
      public void clearContent() {
      }
   }
}
