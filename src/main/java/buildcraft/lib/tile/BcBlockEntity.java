/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.lib.tile;

import buildcraft.lib.misc.BlockDropsUtil;
import buildcraft.lib.nbt.BcOwnerNbt;
import buildcraft.lib.nbt.BcValueIn;
import buildcraft.lib.nbt.BcValueOut;
import buildcraft.api.transport.pipe.IPipeHolder;
import com.mojang.authlib.GameProfile;
import org.jspecify.annotations.Nullable;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public abstract class BcBlockEntity extends BcBaseBlockEntity implements Clearable {
   protected final ItemHandlerManager itemManager = new ItemHandlerManager((handler, slot, before, after) -> this.setChanged());
   @Nullable
   private GameProfile owner;
   private boolean deferredPipeNeighborNotify = false;

   public BcBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
      super(type, pos, state);
   }

   public void onPlayerOpen(Player player) {
   }

   public void onPlayerClose(Player player) {
   }

   public boolean canInteractWith(Player player) {
      // Vanilla's container-validity check: block entity still at its position, player within reach-attribute-aware
      // interaction range -- not a hand-rolled fixed 8-block sphere. Used by every ContainerBCTile via stillValid.
      return Container.stillValidBlockEntity(this, player);
   }

   @Nullable
   public GameProfile getOwner() {
      return this.owner;
   }

   public void setOwner(@Nullable GameProfile owner) {
      this.owner = owner;
   }

   public void onPlacedBy(@Nullable LivingEntity placer, ItemStack stack) {
      if (placer instanceof Player player) {
         this.setOwner(player.getGameProfile());
         this.setChanged();
      }
   }

   public static void guardTileRead(BlockEntity tile, Runnable reader) {
      BcBaseBlockEntity.guardTileRead(tile, reader);
   }

   @Override
   protected void writeData(BcValueOut output) {
      BcOwnerNbt.write(output, this.owner);
   }

   @Override
   protected void readData(BcValueIn input) {
      this.owner = BcOwnerNbt.read(input, this.owner);
   }

   public void addDrops(NonNullList<ItemStack> toDrop, int fortune) {
      this.itemManager.addDrops(toDrop);
   }

   @Override
   public void clearContent() {
      this.itemManager.clear();
   }

   //? if >= 1.21.10 {
   @Override
   //?}
   public void preRemoveSideEffects(BlockPos pos, BlockState state) {
      if (this.level != null && !this.level.isClientSide()) {
         BlockDropsUtil.dropTileContents(this.level, pos, this);
      }

      super.preRemoveSideEffects(pos, state);
   }

   protected void notifyPipeNeighborConnections() {
      if (this.level == null || this.level.isClientSide()) {
         return;
      }

      Block block = this.getBlockState().getBlock();

      for (Direction direction : Direction.values()) {
         BlockPos adjPos = this.worldPosition.relative(direction);
         if (this.level.getBlockEntity(adjPos) instanceof IPipeHolder holder && holder.getPipe() != null) {
            holder.getPipe().markForUpdate();
            holder.wakePipe();
         }

         // neighborChanged's 3rd arg is a @Nullable Orientation from 1.21.2+ (null = no redstone direction),
         // but a non-null source BlockPos on 1.21.1 (passing null there NPEs in the neighbor updater).
         //? if >= 1.21.10 {
         this.level.neighborChanged(adjPos, block, null);
         //?} else {
         /*this.level.neighborChanged(adjPos, block, this.worldPosition);
         *///?}
      }
   }

   protected void schedulePipeNeighborNotify() {
      this.deferredPipeNeighborNotify = true;
   }

   protected void flushPipeNeighborNotify() {
      if (this.deferredPipeNeighborNotify) {
         this.deferredPipeNeighborNotify = false;
         this.notifyPipeNeighborConnections();
      }
   }

   @Nullable
   public Storage<ItemVariant> getSidedItemStorage(@Nullable Direction direction) {
      return direction == null ? null : this.itemManager.getItemStorage(direction);
   }
}
