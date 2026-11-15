/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.lib.tile;

import buildcraft.api.core.BCLog;
import buildcraft.lib.nbt.BcValueIn;
import buildcraft.lib.nbt.BcValueOut;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
//? if >= 1.21.10 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?}

public abstract class BcBaseBlockEntity extends BlockEntity {
   public BcBaseBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
      super(type, pos, state);
   }

   // Subclasses override the version-neutral writeData/readData hooks below (NOT saveAdditional/loadAdditional),
   // and call super.writeData/readData. The version-specific dispatch lives here once.
   //? if >= 1.21.10 {
   @Override
   protected void saveAdditional(ValueOutput output) {
      super.saveAdditional(output);
      this.writeData(new BcValueOut(output));
   }

   @Override
   public void loadAdditional(ValueInput input) {
      super.loadAdditional(input);
      guardTileRead(this, () -> this.readData(new BcValueIn(input)));
   }
   //?} else {
   /*protected void saveAdditional(CompoundTag tag, Provider registries) {
      super.saveAdditional(tag, registries);
      this.writeData(new BcValueOut(tag, registries));
   }

   protected void loadAdditional(CompoundTag tag, Provider registries) {
      super.loadAdditional(tag, registries);
      guardTileRead(this, () -> this.readData(new BcValueIn(tag, registries)));
   }
   *///?}

   /** A read exception must never escape loadAdditional: it would leave the tile empty and the next save persists
    * that (this exact bug once wiped every loaded pipe); log loudly and keep whatever was read before the failure. */
   public static void guardTileRead(BlockEntity tile, Runnable reader) {
      try {
         reader.run();
      } catch (Exception e) {
         BCLog.logger.error(
            "[lib] Failed to read block entity data at " + tile.getBlockPos() + " (" + tile.getClass().getName()
               + "); keeping the partially loaded state so the save is not overwritten with an empty tile", e);
      }
   }

   protected void writeData(BcValueOut output) {
   }

   protected void readData(BcValueIn input) {
   }

   protected boolean sendsUpdateTag() {
      return true;
   }

   @Override
   public CompoundTag getUpdateTag(Provider registries) {
      return this.sendsUpdateTag() ? this.saveCustomOnly(registries) : super.getUpdateTag(registries);
   }

   @Nullable
   @Override
   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return this.sendsUpdateTag() ? ClientboundBlockEntityDataPacket.create(this) : null;
   }

   //? if >= 1.21.10 {
   @Override
   //?}
   public void preRemoveSideEffects(BlockPos pos, BlockState state) {
      //? if >= 1.21.10 {
      super.preRemoveSideEffects(pos, state);
      //?}
   }
}
