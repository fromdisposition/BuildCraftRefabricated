/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.factory.tile;


import buildcraft.lib.misc.BlockDropsUtil;
import buildcraft.lib.fabric.transfer.fluid.FluidStorageOps;
import buildcraft.lib.fluid.display.FluidDisplayNames;
import buildcraft.lib.fluid.identity.FluidIdentity;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import buildcraft.api.tiles.IDebuggable;
import buildcraft.factory.BCFactoryBlockEntities;
import buildcraft.factory.container.ContainerTank;
import buildcraft.lib.fabric.menu.BlockEntityExtendedMenu;
import buildcraft.lib.fabric.transfer.fluid.SingleFluidTank;
import buildcraft.lib.fabric.transfer.fluid.TankColumnFluidStorage;
import buildcraft.lib.fluid.registry.FluidSmoother;
import buildcraft.lib.fluid.stack.FluidStack;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.jspecify.annotations.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import buildcraft.lib.nbt.BcProfiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import buildcraft.lib.nbt.BcValueIn;
import buildcraft.lib.nbt.BcValueOut;
import buildcraft.lib.misc.MessageUtil;
import buildcraft.lib.tile.BcBaseBlockEntity;

public class TileTank extends BcBaseBlockEntity implements MenuProvider, BlockEntityExtendedMenu, IDebuggable {
   public final SingleFluidTank fluidTank = new SingleFluidTank(16000, SingleFluidTank.TankAccess.OPEN, this::requestColumnBalance);
   public final FluidSmoother smoothedTank = new FluidSmoother(this.fluidTank::getAmountMb, this.fluidTank::getFluidStack, this.fluidTank::getCapacityMb);
   private int lastComparatorLevel;
   private int lastSyncedAmount = -1;
   private FluidStack lastSyncedFluid = FluidStack.EMPTY;
   private boolean pendingColumnBalance;
   private static final AtomicInteger COLUMN_EPOCH = new AtomicInteger();
   @Nullable
   private List<TileTank> cachedColumn;
   private int cachedColumnEpoch;

   public TileTank(BlockPos pos, BlockState state) {
      super(BCFactoryBlockEntities.TANK, pos, state);
   }

   public int getComparatorLevel() {
      List<TileTank> column = this.getTankColumn();
      int amountMb = 0;
      int capacityMb = 0;

      for (TileTank segment : column) {
         amountMb += segment.fluidTank.getAmountMb();
         capacityMb += segment.fluidTank.getCapacityMb();
      }

      if (capacityMb <= 0) {
         return 0;
      }

      return amountMb * 14 / capacityMb + (amountMb > 0 ? 1 : 0);
   }

   public void serverTick() {
      if (this.level != null && !this.level.isClientSide()) {
         ProfilerFiller _profiler = BcProfiler.get();
         _profiler.push("buildcraft:tank_serverTick");

         try {
            if (this.pendingColumnBalance) {
               this.pendingColumnBalance = false;
               this.balanceTankFluids();
            }

            int currentAmount = this.fluidTank.getAmountMb();
            FluidStack currentFluid = this.fluidTank.getFluidStack();
            if (currentAmount != this.lastSyncedAmount
               || !FluidIdentity.areEquivalentFluidStacks(currentFluid.isEmpty() ? FluidStack.EMPTY : currentFluid.copyWithAmount(1), this.lastSyncedFluid)) {
               this.lastSyncedAmount = currentAmount;
               this.lastSyncedFluid = currentFluid.isEmpty() ? FluidStack.EMPTY : currentFluid.copyWithAmount(1);
               this.setChanged();
               MessageUtil.sendUpdateToTrackingPlayers(this);
            }

            int compLevel = this.getComparatorLevel();
            if (compLevel != this.lastComparatorLevel) {
               this.lastComparatorLevel = compLevel;
               this.setChanged();
               this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
            }
         } finally {
            _profiler.pop();
         }
      }
   }

   public void clientTick() {
      this.smoothedTank.tick();
   }

   @Override
   public void getDebugInfo(List<String> left, List<String> right, Direction side) {
      String contents = !this.fluidTank.isEmpty() ? "Fluid" : "Empty";
      left.add("fluid = " + FluidDisplayNames.debugString(this.fluidTank.getFluidStack()));
      left.add("current = " + this.fluidTank.getAmountMb() + " of " + contents);
      left.add("lastSent = " + this.lastSyncedAmount + " of " + (!this.fluidTank.isEmpty() ? "Something" : "Nothing"));
   }

   @Override
   public void getClientDebugInfo(List<String> left, List<String> right, Direction side) {
      if (this.smoothedTank != null) {
         this.smoothedTank.getDebugInfo(left, right, side);
         left.add("shown = " + (int)this.smoothedTank.getDisplayAmount() + ", target = " + this.fluidTank.getAmountMb());
      }
   }

   public void balanceTankFluids() {
      if (this.level != null && !this.level.isClientSide()) {
         List<TileTank> tanks = this.getTankColumn();
         FluidStack fluid = FluidStack.EMPTY;

         for (TileTank tile : tanks) {
            FluidStack held = tile.fluidTank.getFluidStack();
            if (!held.isEmpty()) {
               FluidStack heldIdentity = held.copyWithAmount(1);
               if (fluid.isEmpty()) {
                  fluid = heldIdentity;
               } else if (!FluidIdentity.areEquivalentFluidStacks(fluid, heldIdentity)) {
                  return;
               }
            }
         }

         if (!fluid.isEmpty()) {
            if (!fluid.isEmpty() && FluidVariantAttributes.isLighterThanAir(FluidVariant.of(fluid.getFluid()))) {
               TileTank prev = null;

               for (int i = tanks.size() - 1; i >= 0; i--) {
                  TileTank tile = tanks.get(i);
                  if (prev != null) {
                     FluidStorageOps.moveReturningStack(tile.fluidTank, prev.fluidTank, Integer.MAX_VALUE);
                  }

                  prev = tile;
               }
            } else {
               TileTank prev = null;

               for (TileTank tile : tanks) {
                  if (prev != null) {
                     FluidStorageOps.moveReturningStack(tile.fluidTank, prev.fluidTank, Integer.MAX_VALUE);
                  }

                  prev = tile;
               }
            }

            for (TileTank tile : tanks) {
               tile.setChanged();
            }
         }
      }
   }

   public boolean canConnectTo(TileTank other, Direction direction) {
      return true;
   }

   public static boolean canTanksConnect(TileTank from, TileTank to, Direction direction) {
      return from.canConnectTo(to, direction) && to.canConnectTo(from, direction.getOpposite());
   }

   public List<TileTank> getTankColumn() {
      if (this.level == null) {
         return Collections.singletonList(this);
      }

      int epoch = COLUMN_EPOCH.get();
      if (this.cachedColumn == null || this.cachedColumnEpoch != epoch) {
         this.cachedColumn = this.walkTankColumn();
         this.cachedColumnEpoch = epoch;
      }

      return this.cachedColumn;
   }

   private List<TileTank> walkTankColumn() {
      Deque<TileTank> tanks = new ArrayDeque<>();
      tanks.add(this);
      TileTank prevTank = this;

      while (this.level.getBlockEntity(prevTank.worldPosition.above()) instanceof TileTank tankUp && canTanksConnect(prevTank, tankUp, Direction.UP)) {
         tanks.addLast(tankUp);
         prevTank = tankUp;
      }

      prevTank = this;

      while (this.level.getBlockEntity(prevTank.worldPosition.below()) instanceof TileTank tankBelow && canTanksConnect(prevTank, tankBelow, Direction.DOWN)) {
         tanks.addFirst(tankBelow);
         prevTank = tankBelow;
      }

      return Collections.unmodifiableList(new ArrayList<>(tanks));
   }

   @Override
   public void clearRemoved() {
      super.clearRemoved();
      COLUMN_EPOCH.incrementAndGet();
   }

   @Override
   public void setRemoved() {
      super.setRemoved();
      COLUMN_EPOCH.incrementAndGet();
   }

   public TankColumnFluidStorage getColumnFluidStorage() {
      return new TankColumnFluidStorage(this);
   }

   public void requestColumnBalance() {
      this.pendingColumnBalance = true;
   }

   @Override
   public void preRemoveSideEffects(BlockPos pos, BlockState state) {
      if (this.level != null && !this.level.isClientSide()) {
         this.dropSegmentContents(pos);
         this.notifyColumnNeighborsOnRemoval();
      }

      super.preRemoveSideEffects(pos, state);
   }

   private void dropSegmentContents(BlockPos pos) {
      BlockDropsUtil.dropAndDrainFluidShards(this.level, pos, this.fluidTank);
   }

   private void notifyColumnNeighborsOnRemoval() {
      if (this.level == null) {
         return;
      }

      if (this.level.getBlockEntity(this.worldPosition.above()) instanceof TileTank above) {
         above.requestColumnBalance();
      }

      if (this.level.getBlockEntity(this.worldPosition.below()) instanceof TileTank below) {
         below.requestColumnBalance();
      }
   }

   @Override
   protected void writeData(BcValueOut output) {
      this.fluidTank.serialize(output);
   }

   @Override
   protected void readData(BcValueIn input) {
      this.fluidTank.deserialize(input);
      this.pendingColumnBalance = true;
   }

   public void onLoad() {
      if (this.level != null && !this.level.isClientSide()) {
         this.pendingColumnBalance = true;
      }
   }

   @Override
   public BlockEntity asBlockEntity() {
      return this;
   }

   @Override
   public Component getDisplayName() {
      return Component.translatable("block.buildcraftfactory.tank");
   }

   @Override
   public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
      return new ContainerTank(containerId, playerInventory, this);
   }
}
