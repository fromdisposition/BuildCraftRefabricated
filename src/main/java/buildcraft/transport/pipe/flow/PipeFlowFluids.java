/*
 * Copyright (c) 2017 SpaceToad and the BuildCraft team
 * This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy of the MPL was not
 * distributed with this file, You can obtain one at https://mozilla.org/MPL/2.0/
 */

package buildcraft.transport.pipe.flow;

import buildcraft.lib.net.BcPayloadBuffers;
import buildcraft.lib.nbt.BcNbt;
import buildcraft.api.core.BCLog;
import buildcraft.api.core.EnumPipePart;
import buildcraft.api.core.IFluidFilter;
import buildcraft.api.core.SafeTimeTracker;
import buildcraft.api.items.FluidItemDrops;
import buildcraft.api.tiles.IDebuggable;
import buildcraft.api.transport.pipe.IFlowFluid;
import buildcraft.api.transport.pipe.IPipe;
import buildcraft.api.transport.pipe.IPipeHolder;
import buildcraft.api.transport.pipe.PipeApi;
import buildcraft.api.transport.pipe.PipeEvent;
import buildcraft.api.transport.pipe.PipeEventFluid;
import buildcraft.api.transport.pipe.IPipeEventBus;
import buildcraft.api.transport.pipe.PipeEventStatement;
import buildcraft.api.transport.pipe.PipeFlow;
import buildcraft.core.BCCoreConfig;
import buildcraft.lib.fabric.BcRegistryUtil;
import buildcraft.lib.fabric.transfer.fluid.FluidStorageOps;
import buildcraft.lib.fabric.transfer.fluid.ItemFluidLookup;
import buildcraft.lib.fluid.stack.FluidStack;
import buildcraft.lib.misc.MathUtil;
import buildcraft.lib.fabric.transfer.fluid.FluidStorageSnapshot;
import buildcraft.transport.BCTransportStatements;
import buildcraft.transport.tile.TilePipeHolder;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nonnull;
import org.jspecify.annotations.Nullable;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public class PipeFlowFluids extends PipeFlow implements IFlowFluid, IDebuggable {
   private static final int DIRECTION_COOLDOWN = 60;
   public static final int NET_FLUID_AMOUNTS = 2;
   public static final double FLOW_MULTIPLIER = 0.016;
   private final PipeApi.FluidTransferInfo fluidTransferInfo = PipeApi.getFluidTransferInfo(this.pipe.getDefinition());
   public final int capacity = Math.max(1000, this.fluidTransferInfo.transferPerTick * 10);
   private final Map<EnumPipePart, PipeFlowFluids.Section> sections = new EnumMap<>(EnumPipePart.class);
   @Nonnull
   private FluidStack currentFluid = FluidStack.EMPTY;
   private int currentDelay;
   private SafeTimeTracker tracker;
   private long lastMessage;
   private long lastMessageMinus1;
   /** Latched until the amounts/direction payload is actually sent, so the final (often zero) state is not dropped by the rate limit. */
   private boolean amountsSendPending;
   public transient Fluid renderCacheFluid;
   public transient buildcraft.lib.client.fluid.BcFluidAppearance renderCacheAppearance;
   public transient net.minecraft.client.renderer.texture.TextureAtlasSprite renderCacheSprite;
   public transient final float[] renderCacheRgba = new float[]{1.0F, 1.0F, 1.0F, 1.0F};
   public transient boolean renderCacheTranslucent;
   public transient boolean renderCacheGas;
   private PipeEventFluid.@Nullable SideCheck routingFluidSideCheck;
   private PipeEventFluid.@Nullable PreMoveToCentre routingPreMove;
   private PipeEventFluid.@Nullable OnMoveToCentre routingOnMove;
   private PipeEventFluid.@Nullable TryInsert routingTryInsert;
   private final FluidPipeMovement.Host fluidMovementHost = new FluidPipeMovement.Host() {
      @Override
      public PipeFlowFluids flow() {
         return PipeFlowFluids.this;
      }

      @Override
      public FluidStack currentFluid() {
         return PipeFlowFluids.this.currentFluid;
      }

      @Override
      public int transferPerTick() {
         return PipeFlowFluids.this.fluidTransferInfo.transferPerTick;
      }

      @Override
      public int capacity() {
         return PipeFlowFluids.this.capacity;
      }

      @Override
      public boolean sectionCanOutput(EnumPipePart part) {
         return PipeFlowFluids.this.sections.get(part).getCurrentDirection().canOutput();
      }

      @Override
      public boolean sectionCanInput(EnumPipePart part) {
         return PipeFlowFluids.this.sections.get(part).getCurrentDirection().canInput();
      }

      @Override
      public int sectionDrain(EnumPipePart part, int max, boolean commit) {
         return PipeFlowFluids.this.sections.get(part).drainInternal(max, commit);
      }

      @Override
      public int sectionFill(EnumPipePart part, int max, boolean commit) {
         return PipeFlowFluids.this.sections.get(part).fill(max, commit);
      }

      @Override
      public int sectionMaxFill(EnumPipePart part) {
         return PipeFlowFluids.this.sections.get(part).getMaxFilled();
      }

      @Override
      public int centerMaxDrain() {
         return PipeFlowFluids.this.sections.get(EnumPipePart.CENTER).getMaxDrained();
      }

      @Override
      public int centerMaxFill() {
         return PipeFlowFluids.this.sections.get(EnumPipePart.CENTER).getMaxFilled();
      }

      @Override
      public int centerAmount() {
         return PipeFlowFluids.this.sections.get(EnumPipePart.CENTER).amount;
      }

      @Override
      public void setSectionCooldownOutput(EnumPipePart part) {
         PipeFlowFluids.this.sections.get(part).ticksInDirection = DIRECTION_COOLDOWN;
      }

      @Override
      public void setSectionCooldownInput(EnumPipePart part) {
         PipeFlowFluids.this.sections.get(part).ticksInDirection = -DIRECTION_COOLDOWN;
      }

      @Override
      public boolean hasExternalFluidStorage(Direction direction) {
         return PipeNeighborFluidAccess.canConnect(PipeFlowFluids.this.pipe.getHolder(), direction);
      }

      @Override
      public Storage<FluidVariant> externalFluidStorage(Direction direction) {
         return PipeNeighborFluidAccess.storage(PipeFlowFluids.this.pipe.getHolder(), direction);
      }

      @Override
      public void fireEvent(PipeEvent event) {
         PipeFlowFluids.this.pipe.getHolder().fireEvent(event);
      }

      @Override
      public PipeEventFluid.SideCheck sideCheck(FluidStack fluid) {
         return PipeFlowFluids.this.sideCheckEvent(fluid);
      }

      @Override
      public PipeEventFluid.PreMoveToCentre preMoveToCentre(FluidStack fluid, int totalAcceptable, int[] totalOffered, int[] actuallyOffered) {
         return PipeFlowFluids.this.preMoveEvent(fluid, totalAcceptable, totalOffered, actuallyOffered);
      }

      @Override
      public PipeEventFluid.OnMoveToCentre onMoveToCentre(FluidStack fluid, int[] fluidLeavingSide, int[] fluidEnteringCentre) {
         return PipeFlowFluids.this.onMoveEvent(fluid, fluidLeavingSide, fluidEnteringCentre);
      }
   };

   private PipeEventFluid.SideCheck sideCheckEvent(FluidStack fluid) {
      IPipeHolder holder = this.pipe.getHolder();
      if (this.routingFluidSideCheck == null) {
         this.routingFluidSideCheck = new PipeEventFluid.SideCheck(holder, this, fluid);
      } else {
         this.routingFluidSideCheck.prepare(fluid);
      }

      return this.routingFluidSideCheck;
   }

   private PipeEventFluid.PreMoveToCentre preMoveEvent(FluidStack fluid, int totalAcceptable, int[] totalOffered, int[] actuallyOffered) {
      IPipeHolder holder = this.pipe.getHolder();
      if (this.routingPreMove == null) {
         this.routingPreMove = new PipeEventFluid.PreMoveToCentre(holder, this, fluid, totalAcceptable, totalOffered, actuallyOffered);
      } else {
         this.routingPreMove.prepare(fluid, totalAcceptable);
      }

      return this.routingPreMove;
   }

   private PipeEventFluid.OnMoveToCentre onMoveEvent(FluidStack fluid, int[] fluidLeavingSide, int[] fluidEnteringCentre) {
      IPipeHolder holder = this.pipe.getHolder();
      if (this.routingOnMove == null) {
         this.routingOnMove = new PipeEventFluid.OnMoveToCentre(holder, this, fluid, fluidLeavingSide, fluidEnteringCentre);
      } else {
         this.routingOnMove.prepare(fluid);
      }

      return this.routingOnMove;
   }

   private SafeTimeTracker getTracker() {
      if (this.tracker == null) {
         this.tracker = new SafeTimeTracker(BCCoreConfig.networkUpdateRate.get(), 4L);
      }

      return this.tracker;
   }

   public PipeFlowFluids(IPipe pipe) {
      super(pipe);

      for (EnumPipePart part : EnumPipePart.VALUES) {
         this.sections.put(part, new PipeFlowFluids.Section(part));
      }
   }

   public PipeFlowFluids(IPipe pipe, CompoundTag nbt) {
      super(pipe, nbt);

      for (EnumPipePart part : EnumPipePart.VALUES) {
         this.sections.put(part, new PipeFlowFluids.Section(part));
      }

      this.readFluidAndSections(nbt);
   }

   @Override
   public CompoundTag writeToNbt() {
      CompoundTag nbt = super.writeToNbt();
      if (!this.currentFluid.isEmpty()) {
         nbt.putString("fluid_id", BuiltInRegistries.FLUID.getKey(this.currentFluid.getFluid()).toString());

         for (EnumPipePart part : EnumPipePart.VALUES) {
            int direction = part.getIndex();
            CompoundTag subTag = new CompoundTag();
            this.sections.get(part).writeToNbt(subTag);
            nbt.put("tank[" + direction + "]", subTag);
         }
      }

      return nbt;
   }


   private static FluidStack fluidFromId(String fluidId) {
      if (fluidId.isEmpty()) {
         return FluidStack.EMPTY;
      }

      Fluid fluid = BcRegistryUtil.getFluid(Identifier.parse(fluidId));
      return fluid != null && fluid != Fluids.EMPTY ? new FluidStack(fluid, 1000) : FluidStack.EMPTY;
   }

   @Override
   public void readFromNbt(CompoundTag nbt) {
      this.readFluidAndSections(nbt);
   }

   private void readFluidAndSections(CompoundTag nbt) {
      FluidStack fluid = nbt.contains("fluid_id") ? fluidFromId(BcNbt.getString(nbt, "fluid_id", "")) : FluidStack.EMPTY;
      // setFluid (not a raw field write) so currentDelay/incoming[] are sized for the fluid before the sections read into them.
      this.setFluid(fluid);

      for (EnumPipePart part : EnumPipePart.VALUES) {
         PipeFlowFluids.Section section = this.sections.get(part);
         String key = "tank[" + part.getIndex() + "]";
         // writeToNbt omits the tanks when empty, and an unregistered fluid id must not keep amounts with no fluid.
         if (!fluid.isEmpty() && nbt.contains(key)) {
            section.readFromNbt(BcNbt.getCompound(nbt, key));
         } else {
            section.clearAmounts();
         }
      }
   }

   @Override
   public boolean canConnect(Direction face, PipeFlow other) {
      return other instanceof IFlowFluid;
   }

   @Override
   public boolean canConnect(Direction face, BlockEntity oTile) {
      return PipeNeighborFluidAccess.canConnect(this.pipe.getHolder(), face);
   }

   @Nullable
   public Storage<FluidVariant> getFluidStorage(@Nullable Direction facing) {
      PipeFlowFluids.Section section = this.sections.get(facing == null ? EnumPipePart.CENTER : EnumPipePart.fromFacing(facing));
      return section == null ? null : section.fluidStorage;
   }

   @Override
   public void addDrops(NonNullList<ItemStack> toDrop, int fortune) {
      super.addDrops(toDrop, fortune);
      if (!this.currentFluid.isEmpty()) {
         int totalAmount = 0;

         for (EnumPipePart part : EnumPipePart.VALUES) {
            totalAmount += this.sections.get(part).amount;
         }

         if (totalAmount > 0) {
            FluidItemDrops.addFluidDrops(toDrop, this.currentFluid.copyWithAmount(totalAmount));
         }
      }
   }

   public boolean doesContainFluid() {
      for (EnumPipePart part : EnumPipePart.VALUES) {
         if (this.sections.get(part).amount > 0) {
            return true;
         }
      }

      return false;
   }

   public static void addTriggers(PipeEventStatement.AddTriggerInternal event) {
      event.triggers.add(BCTransportStatements.TRIGGER_FLUIDS_TRAVERSING);
      event.triggers.add(BCTransportStatements.TRIGGER_PIPE_EMPTY);
   }

   @Override
   public void registerEventHandlers(IPipeEventBus bus) {
      bus.on(PipeEventStatement.AddTriggerInternal.class, this, PipeFlowFluids::addTriggers);
   }

   @Override
   public FluidStack tryExtractFluid(int millibuckets, Direction from, FluidStack filter, boolean simulate) {
      if (from != null && millibuckets > 0) {
         Storage<FluidVariant> storage = PipeNeighborFluidAccess.storage(this.pipe.getHolder(), from);
         if (storage == null) {
            return null;
         }

         PipeFlowFluids.Section section = this.sections.get(EnumPipePart.fromFacing(from));
         PipeFlowFluids.Section middle = this.sections.get(EnumPipePart.CENTER);
         millibuckets = Math.min(millibuckets, this.capacity * 2 - section.amount - middle.amount);
         if (millibuckets <= 0) {
            return null;
         }

         FluidStack resource;
         if (filter != null && !filter.isEmpty()) {
            resource = filter.copyWithAmount(1);
         } else {
            resource = ItemFluidLookup.firstFluid(storage);
            if (resource == null || resource.isEmpty()) {
               return null;
            }
         }

         // Same identity gate as insertFluidsForce/Section.insert: accepting a different neighbour fluid here
         // would relabel it as currentFluid, an unbounded dupe with a cheap source fluid.
         if (!this.currentFluid.isEmpty() && !FluidStack.isSameFluidSameComponents(this.currentFluid, resource)) {
            return null;
         }

         int extracted = FluidStorageOps.extractFluidMb(storage, resource, millibuckets, !simulate);
         if (extracted <= 0) {
            return null;
         }

         FluidStack toAdd = resource.copyWithAmount(extracted);
         if (this.currentFluid.isEmpty() && !simulate) {
            this.setFluid(toAdd);
         }

         int reallyFilled = section.fillInternal(extracted, !simulate);
         int leftOver = extracted - reallyFilled;
         reallyFilled += middle.fillInternal(leftOver, !simulate);
         if (!simulate) {
            section.ticksInDirection = -DIRECTION_COOLDOWN;
         }

         if (reallyFilled != extracted) {
            BCLog.logger.warn("[tryExtractFluid] Filled " + reallyFilled + " != extracted " + extracted + " @" + this.pipe.getHolder().getPipePos());
         }

         return toAdd;
      } else {
         return null;
      }
   }

   @Override
   public Object tryExtractFluidAdv(int millibuckets, Direction from, IFluidFilter filter, boolean simulate) {
      if (from != null && millibuckets > 0) {
         FluidStack stackFilter = null;
         if (filter != null) {
            Storage<FluidVariant> storage = PipeNeighborFluidAccess.storage(this.pipe.getHolder(), from);
            if (storage == null) {
               return null;
            }

            FluidStack probe = FluidStorageSnapshot.identityFrom(storage);
            if (!probe.isEmpty() && filter.matches(probe)) {
               stackFilter = probe;
            }

            if (stackFilter == null) {
               return null;
            }
         }

         return this.tryExtractFluid(millibuckets, from, stackFilter, simulate);
      } else {
         return null;
      }
   }

   @Override
   public int insertFluidsForce(FluidStack fluid, @Nullable Direction from, boolean simulate) {
      PipeFlowFluids.Section s = this.sections.get(EnumPipePart.CENTER);
      if (fluid == null || fluid.isEmpty()) {
         return 0;
      }

      if (!this.currentFluid.isEmpty() && !FluidStack.isSameFluidSameComponents(this.currentFluid, fluid)) {
         return 0;
      }

      if (this.currentFluid.isEmpty() && !simulate) {
         this.setFluid(fluid.copy());
      }

      int filled = s.fill(fluid.getAmount(), !simulate);
      if (filled == 0) {
         return 0;
      }

      if (simulate) {
         return filled;
      }

      if (from != null) {
         this.sections.get(EnumPipePart.fromFacing(from)).ticksInDirection = -DIRECTION_COOLDOWN;
      }

      return filled;
   }

   @Nullable
   @Override
   public FluidStack extractFluidsForce(int min, int max, @Nullable Direction section, boolean simulate) {
      if (min > max) {
         throw new IllegalArgumentException("Minimum (" + min + ") > maximum (" + max + ")");
      }

      if (max < 0) {
         return null;
      }

      PipeFlowFluids.Section s = this.sections.get(EnumPipePart.fromFacing(section));
      if (s.amount < min) {
         return null;
      }

      int amount = MathUtil.clamp(s.amount, min, max);
      FluidStack fluid = this.currentFluid.copyWithAmount(amount);
      if (!simulate) {
         s.forceDrain(amount);
         this.markSaveDirty();
         if (s.amount == 0) {
            boolean isEmpty = true;

            for (PipeFlowFluids.Section s2 : this.sections.values()) {
               isEmpty &= s2.amount == 0;
            }

            if (isEmpty) {
               this.setFluid(FluidStack.EMPTY);
            }
         }
      }

      return fluid;
   }

   @Override
   public void getDebugInfo(List<String> left, List<String> right, Direction side) {
      boolean isClient = this.pipe.getHolder().getPipeWorld().isClientSide();
      left.add(" - fluid = " + (this.currentFluid.isEmpty() ? "empty" : this.currentFluid.getHoverName().getString()));

      for (EnumPipePart part : EnumPipePart.VALUES) {
         PipeFlowFluids.Section section = this.sections.get(part);
         if (section != null) {
            StringBuilder line = new StringBuilder(" - ");
            line.append(part.face == null ? "center" : part.face.getName());
            line.append(" = ");
            int amount = isClient ? section.target : section.amount;
            line.append(amount > 0 ? ChatFormatting.GREEN : "");
            line.append(amount).append("").append(ChatFormatting.RESET).append("mB");
            line.append(" ").append(section.getCurrentDirection()).append(" (").append(section.ticksInDirection).append(")");
            line.append(" [");
            int last = -1;
            int skipped = 0;

            for (int i : section.incoming) {
               if (i != last) {
                  if (skipped > 0) {
                     line.append("...").append(skipped).append("... ");
                     skipped = 0;
                  }

                  last = i;
                  line.append(i).append(", ");
               } else {
                  skipped++;
               }
            }

            if (skipped > 0) {
               line.append("...").append(skipped).append("... ");
            }

            line.append("0]");
            left.add(line.toString());
         }
      }
   }

   public FluidStack getFluidStackForRender() {
      return this.currentFluid.isEmpty() ? null : this.currentFluid;
   }

   public void writeAmountsForRender(float partialTicks, double[] out) {
      boolean clientSide = this.pipe.getHolder().getPipeWorld().isClientSide();
      double pt = partialTicks;
      double invPt = 1.0F - partialTicks;

      for (EnumPipePart part : EnumPipePart.VALUES) {
         PipeFlowFluids.Section s = this.sections.get(part);
         int i = part.getIndex();
         if (clientSide) {
            out[i] = s.clientAmountLast * invPt + s.clientAmountThis * pt;
         } else {
            out[i] = s.amount;
         }
      }
   }

   private void setFluid(@Nonnull FluidStack fluid) {
      this.currentFluid = fluid;
      // currentDelay must stay >= 1: currentTime is taken % currentDelay every tick and incoming[] is sized by it.
      this.currentDelay = Math.max(1, (int)PipeApi.getFluidTransferInfo(this.pipe.getDefinition()).transferDelayMultiplier);
      // Keep ticking until the onTick diff check has run (and sent) for this change, e.g. the pipe just emptied.
      this.amountsSendPending = true;

      for (PipeFlowFluids.Section section : this.sections.values()) {
         section.incoming = new int[this.currentDelay];
         section.incomingTotalCache = 0;
         section.currentTime = 0;
         section.ticksInDirection = 0;
      }

      if (this.pipe.getHolder().getPipeWorld() != null && !this.pipe.getHolder().getPipeWorld().isClientSide()) {
         this.markSaveDirty();
      }
   }

   @Override
   public boolean hasSimulationWork() {
      return !this.currentFluid.isEmpty() || this.amountsSendPending;
   }

   @Override
   public boolean hasClientSimulationWork() {
      if (!this.currentFluid.isEmpty()) {
         return true;
      }

      for (EnumPipePart part : EnumPipePart.VALUES) {
         PipeFlowFluids.Section section = this.sections.get(part);
         if (section.target != 0 || section.clientAmountThis != 0 || section.clientAmountLast != 0) {
            return true;
         }
      }

      return false;
   }

   @Override
   public boolean requiresPeriodicSave() {
      return !this.currentFluid.isEmpty();
   }

   private void markSaveDirty() {
      if (this.pipe.getHolder().getPipeTile() instanceof TilePipeHolder tile) {
         tile.markPipeSaveDirty();
      }
   }

   @Override
   public void onTick() {
      Level world = this.pipe.getHolder().getPipeWorld();
      if (world.isClientSide()) {
         for (EnumPipePart part : EnumPipePart.VALUES) {
            this.sections.get(part).tickClient();
         }
      } else {
         if (!this.currentFluid.isEmpty()) {
            int totalFluid = 0;
            boolean canOutput = false;

            for (EnumPipePart part : EnumPipePart.VALUES) {
               PipeFlowFluids.Section section = this.sections.get(part);
               section.currentTime = (section.currentTime + 1) % this.currentDelay;
               section.advanceForMovement();
               totalFluid += section.amount;
               if (section.getCurrentDirection().canOutput()) {
                  canOutput = true;
               }
            }

            if (totalFluid == 0) {
               this.setFluid(FluidStack.EMPTY);
            } else {
               if (canOutput) {
                  FluidPipeMovement.moveFromPipe(this.fluidMovementHost);
               }

               FluidPipeMovement.moveFromCenter(this.fluidMovementHost);
               FluidPipeMovement.moveToCenter(this.fluidMovementHost);
            }

            for (EnumPipePart part : EnumPipePart.VALUES) {
               PipeFlowFluids.Section section = this.sections.get(part);
               if (section.ticksInDirection > 0) {
                  section.ticksInDirection--;
               } else if (section.ticksInDirection < 0) {
                  section.ticksInDirection++;
               }
            }
         }

         boolean send = false;

         for (EnumPipePart part : EnumPipePart.VALUES) {
            PipeFlowFluids.Section section = this.sections.get(part);
            if (section.amount != section.lastSentAmount) {
               send = true;
               break;
            }

            PipeFlowFluids.Dir should = PipeFlowFluids.Dir.get(section.ticksInDirection);
            if (section.lastSentDirection != should) {
               send = true;
               break;
            }
         }

         this.amountsSendPending = send;
         if (send && this.getTracker().markTimeIfDelay(world)) {
            this.sendPayload(NET_FLUID_AMOUNTS);
            this.amountsSendPending = false;
            // Every amount/direction change is eventually sent (latched above), so this marks each change for save once per send.
            this.markSaveDirty();
         }
      }
   }

   @Override
   public void writePayload(int id, FriendlyByteBuf buffer) {
      if (id == NET_FLUID_AMOUNTS || id == NET_ID_FULL_STATE) {
         boolean full = id == 0;
         if (this.currentFluid.isEmpty()) {
            buffer.writeBoolean(false);
         } else {
            buffer.writeBoolean(true);
            buffer.writeUtf(BuiltInRegistries.FLUID.getKey(this.currentFluid.getFluid()).toString());
         }

         for (EnumPipePart part : EnumPipePart.VALUES) {
            PipeFlowFluids.Section section = this.sections.get(part);
            if (full) {
               buffer.writeShort(section.amount);
            } else if (section.amount == section.lastSentAmount) {
               buffer.writeBoolean(false);
            } else {
               buffer.writeBoolean(true);
               buffer.writeShort(section.amount);
               section.lastSentAmount = section.amount;
            }

            PipeFlowFluids.Dir should = PipeFlowFluids.Dir.get(section.ticksInDirection);
            BcPayloadBuffers.writeEnum(buffer, should);
            section.lastSentDirection = should;
         }
      }
   }

   @Override
   public void readPayload(int id, FriendlyByteBuf buffer) {
      if (id == NET_FLUID_AMOUNTS || id == NET_ID_FULL_STATE) {
         boolean full = id == 0;
         if (buffer.readBoolean()) {
            FluidStack parsed = fluidFromId(buffer.readUtf());
            if (!parsed.isEmpty()) {
               this.currentFluid = parsed;
            }
         } else {
            this.currentFluid = FluidStack.EMPTY;
         }

         for (EnumPipePart part : EnumPipePart.VALUES) {
            PipeFlowFluids.Section section = this.sections.get(part);
            if (full || buffer.readBoolean()) {
               section.target = buffer.readShort();
               if (full || section.target == 0) {
                  section.clientAmountLast = section.clientAmountThis = section.target;
               }
            }

            PipeFlowFluids.Dir dir = BcPayloadBuffers.readEnum(buffer, PipeFlowFluids.Dir.class);
            section.ticksInDirection = dir == PipeFlowFluids.Dir.NONE ? 0 : (dir == PipeFlowFluids.Dir.IN ? -DIRECTION_COOLDOWN : DIRECTION_COOLDOWN);
         }

         this.lastMessageMinus1 = this.lastMessage;
         this.lastMessage = this.pipe.getHolder().getPipeWorld().getGameTime();
      }
   }

   enum Dir {
      IN(-1),
      NONE(0),
      OUT(1);

      final byte nbtValue;

      Dir(int nbtValue) {
         this.nbtValue = (byte)nbtValue;
      }

      public boolean canInput() {
         return this != OUT;
      }

      public boolean canOutput() {
         return this != IN;
      }

      public static PipeFlowFluids.Dir get(int dir) {
         if (dir == 0) {
            return NONE;
         } else {
            return dir < 0 ? IN : OUT;
         }
      }
   }

   /** Restored field-directly, not via setFluid, which would clobber the per-section arrays the section snapshots restore. */
   private record FlowFluidState(FluidStack fluid, int delay) {
   }

   final SnapshotParticipant<PipeFlowFluids.FlowFluidState> transactionFluidState = new SnapshotParticipant<>() {
      @Override
      protected PipeFlowFluids.FlowFluidState createSnapshot() {
         return new PipeFlowFluids.FlowFluidState(PipeFlowFluids.this.currentFluid, PipeFlowFluids.this.currentDelay);
      }

      @Override
      protected void readSnapshot(PipeFlowFluids.FlowFluidState state) {
         PipeFlowFluids.this.currentFluid = state.fluid();
         PipeFlowFluids.this.currentDelay = state.delay();
      }
   };

   private record FluidSectionState(int amount, int currentTime, int[] incoming, int incomingTotalCache, int ticksInDirection) {
   }

   class Section extends SnapshotParticipant<PipeFlowFluids.FluidSectionState> {
      final EnumPipePart part;
      final PipeFluidSectionStorage fluidStorage;
      int amount = 0;
      int lastSentAmount = 0;
      PipeFlowFluids.Dir lastSentDirection = PipeFlowFluids.Dir.NONE;
      int currentTime = 0;
      int[] incoming = new int[1];
      int incomingTotalCache = 0;
      int ticksInDirection = 0;
      int clientAmountThis;
      int clientAmountLast;
      int target = 0;
      double offsetLastX;
      double offsetLastY;
      double offsetLastZ;
      double offsetThisX;
      double offsetThisY;
      double offsetThisZ;

      Section(EnumPipePart part) {
         this.part = part;
         this.fluidStorage = new PipeFluidSectionStorage(this);
      }

      @Override
      protected PipeFlowFluids.FluidSectionState createSnapshot() {
         return new PipeFlowFluids.FluidSectionState(this.amount, this.currentTime, this.incoming.clone(), this.incomingTotalCache, this.ticksInDirection);
      }

      @Override
      protected void readSnapshot(PipeFlowFluids.FluidSectionState state) {
         this.amount = state.amount();
         this.currentTime = state.currentTime();
         this.incoming = state.incoming();
         this.incomingTotalCache = state.incomingTotalCache();
         this.ticksInDirection = state.ticksInDirection();
      }

      void writeToNbt(CompoundTag nbt) {
         nbt.putShort("amount", (short)this.amount);
         nbt.putShort("lastSentAmount", (short)this.lastSentAmount);
         nbt.putShort("ticksInDirection", (short)this.ticksInDirection);
         nbt.putShort("currentTime", (short)this.currentTime);

         for (int i = 0; i < this.incoming.length; i++) {
            nbt.putShort("in[" + i + "]", (short)this.incoming[i]);
         }
      }

      void readFromNbt(CompoundTag nbt) {
         this.amount = nbt.contains("amount") ? BcNbt.getShort(nbt, "amount", (short)0) : BcNbt.getShort(nbt, "capacity", (short)0);
         this.lastSentAmount = BcNbt.getShort(nbt, "lastSentAmount", (short)0);
         this.ticksInDirection = BcNbt.getShort(nbt, "ticksInDirection", (short)0);
         this.currentTime = this.incoming.length == 0 ? 0 : Math.floorMod(BcNbt.getShort(nbt, "currentTime", (short)0), this.incoming.length);
         this.target = this.amount;
         this.clientAmountThis = this.amount;
         this.clientAmountLast = this.amount;
         this.incomingTotalCache = 0;

         for (int i = 0; i < this.incoming.length; i++) {
            this.incomingTotalCache = this.incomingTotalCache + (this.incoming[i] = Math.max(0, BcNbt.getShort(nbt, "in[" + i + "]", (short)0)));
         }

         this.trimDelayedFluidToAmount();
      }

      void clearAmounts() {
         this.amount = 0;
         this.lastSentAmount = 0;
         this.ticksInDirection = 0;
         this.target = 0;
         this.clientAmountThis = 0;
         this.clientAmountLast = 0;
         this.incomingTotalCache = 0;
         Arrays.fill(this.incoming, 0);
      }

      int getMaxFilled() {
         return FluidPipeSectionLimits.maxFilled(
            PipeFlowFluids.this.capacity, this.amount, PipeFlowFluids.this.fluidTransferInfo.transferPerTick, this.incoming[this.currentTime]
         );
      }

      int getMaxDrained() {
         return FluidPipeSectionLimits.maxDrained(this.amount, this.incomingTotalCache, PipeFlowFluids.this.fluidTransferInfo.transferPerTick);
      }

      int fill(int maxFill, boolean doFill) {
         int amountToFill = Math.min(this.getMaxFilled(), maxFill);
         if (amountToFill <= 0) {
            return 0;
         }

         if (doFill) {
            this.incoming[this.currentTime] = this.incoming[this.currentTime] + amountToFill;
            this.incomingTotalCache += amountToFill;
            this.amount += amountToFill;
         }

         return amountToFill;
      }

      public int fillInternal(int maxFill, boolean doFill) {
         int amountToFill = Math.min(PipeFlowFluids.this.capacity - this.amount, maxFill);
         if (amountToFill <= 0) {
            return 0;
         }

         if (doFill) {
            this.incoming[this.currentTime] = this.incoming[this.currentTime] + amountToFill;
            this.incomingTotalCache += amountToFill;
            this.amount += amountToFill;
         }

         return amountToFill;
      }

      int drainInternal(int maxDrain, boolean doDrain) {
         maxDrain = Math.min(maxDrain, this.getMaxDrained());
         if (maxDrain <= 0) {
            return 0;
         }

         if (doDrain) {
            this.amount -= maxDrain;
         }

         return maxDrain;
      }

      void advanceForMovement() {
         this.incomingTotalCache = this.incomingTotalCache - this.incoming[this.currentTime];
         this.incoming[this.currentTime] = 0;
      }

      void forceDrain(int maxDrain) {
         int drained = Math.min(Math.max(0, maxDrain), this.amount);
         if (drained <= 0) {
            return;
         }

         int matured = Math.max(0, this.amount - this.incomingTotalCache);
         int delayedToRemove = Math.max(0, drained - matured);
         this.amount -= drained;
         this.removeDelayedFluid(delayedToRemove);
         this.trimDelayedFluidToAmount();
      }

      private void trimDelayedFluidToAmount() {
         if (this.incomingTotalCache > this.amount) {
            this.removeDelayedFluid(this.incomingTotalCache - this.amount);
         }
      }

      private void removeDelayedFluid(int toRemove) {
         int remaining = Math.min(Math.max(0, toRemove), this.incomingTotalCache);

         for (int age = 0; age < this.incoming.length && remaining > 0; age++) {
            int index = Math.floorMod(this.currentTime - age, this.incoming.length);
            int removed = Math.min(this.incoming[index], remaining);
            this.incoming[index] -= removed;
            this.incomingTotalCache -= removed;
            remaining -= removed;
         }
      }

      void setTime(int current) {
         this.currentTime = current;
      }

      PipeFlowFluids.Dir getCurrentDirection() {
         return this.ticksInDirection == 0 ? PipeFlowFluids.Dir.NONE : (this.ticksInDirection < 0 ? PipeFlowFluids.Dir.IN : PipeFlowFluids.Dir.OUT);
      }

      boolean tickClient() {
         this.clientAmountLast = this.clientAmountThis;
         if (this.target != this.clientAmountThis) {
            if (this.target == 0) {
               this.clientAmountThis = 0;
            } else {
               int delta = this.target - this.clientAmountThis;
               long msgDelta = PipeFlowFluids.this.lastMessage - PipeFlowFluids.this.lastMessageMinus1;
               msgDelta = MathUtil.clamp((int)msgDelta, 1, 60);
               if (Math.abs(delta) < msgDelta) {
                  this.clientAmountThis += delta;
               } else {
                  this.clientAmountThis += delta / (int)msgDelta;
               }
            }
         }

         if (this.clientAmountThis == 0 && this.clientAmountLast == 0) {
            this.offsetThisX = 0.0;
            this.offsetThisY = 0.0;
            this.offsetThisZ = 0.0;
         }

         this.offsetLastX = this.offsetThisX;
         this.offsetLastY = this.offsetThisY;
         this.offsetLastZ = this.offsetThisZ;
         if (this.part.face == null) {
            double dirX = 0.0;
            double dirY = 0.0;
            double dirZ = 0.0;

            for (EnumPipePart p : EnumPipePart.FACES) {
               PipeFlowFluids.Section s = PipeFlowFluids.this.sections.get(p);
               if (s.ticksInDirection > 0) {
                  dirX += p.face.getStepX();
                  dirY += p.face.getStepY();
                  dirZ += p.face.getStepZ();
               }
            }

            for (EnumPipePart p : EnumPipePart.FACES) {
               PipeFlowFluids.Section s = PipeFlowFluids.this.sections.get(p);
               if (s.ticksInDirection < 0) {
                  dirX -= p.face.getStepX();
                  dirY -= p.face.getStepY();
                  dirZ -= p.face.getStepZ();
               }
            }

            dirX = Math.signum(dirX);
            dirY = Math.signum(dirY);
            dirZ = Math.signum(dirZ);
            this.offsetThisX += dirX * -FLOW_MULTIPLIER;
            this.offsetThisY += dirY * -FLOW_MULTIPLIER;
            this.offsetThisZ += dirZ * -FLOW_MULTIPLIER;
         } else {
            double mult = Math.signum(this.ticksInDirection);
            double delta = -FLOW_MULTIPLIER * mult;
            this.offsetThisX = this.offsetLastX + this.part.face.getStepX() * delta;
            this.offsetThisY = this.offsetLastY + this.part.face.getStepY() * delta;
            this.offsetThisZ = this.offsetLastZ + this.part.face.getStepZ() * delta;
         }

         double dx = this.offsetThisX >= 0.5 ? -1.0 : (this.offsetThisX <= -0.5 ? 1.0 : 0.0);
         double dy = this.offsetThisY >= 0.5 ? -1.0 : (this.offsetThisY <= -0.5 ? 1.0 : 0.0);
         double dz = this.offsetThisZ >= 0.5 ? -1.0 : (this.offsetThisZ <= -0.5 ? 1.0 : 0.0);
         if (dx != 0.0 || dy != 0.0 || dz != 0.0) {
            this.offsetThisX += dx;
            this.offsetThisY += dy;
            this.offsetThisZ += dz;
            this.offsetLastX += dx;
            this.offsetLastY += dy;
            this.offsetLastZ += dz;
         }

         return this.clientAmountThis > 0 | this.clientAmountLast > 0;
      }

      int size() {
         return 1;
      }

      FluidStack getFluidStack(int index) {
         return index == 0 && !PipeFlowFluids.this.currentFluid.isEmpty() && this.amount > 0 ? PipeFlowFluids.this.currentFluid.copy() : FluidStack.EMPTY;
      }

      long getAmountAsLong(int index) {
         return index == 0 ? this.amount : 0L;
      }

      long getCapacityAsLong(int index, FluidStack fluid) {
         return index == 0 ? PipeFlowFluids.this.capacity : 0L;
      }

      boolean isValid(int index, FluidStack fluid) {
         return index != 0
            ? false
            : PipeFlowFluids.this.currentFluid.isEmpty() || FluidStack.isSameFluidSameComponents(PipeFlowFluids.this.currentFluid, fluid);
      }

      int insert(int index, FluidStack fluid, int insertAmount, TransactionContext transaction) {
         if (index != 0) {
            return 0;
         }

         FluidStack fluidStack = fluid.isEmpty() ? FluidStack.EMPTY : fluid.copyWithAmount(insertAmount);
         if (this.getCurrentDirection().canInput() && (this.part.face == null || PipeFlowFluids.this.pipe.isConnected(this.part.face)) && !fluidStack.isEmpty()) {
            IPipeHolder holder = PipeFlowFluids.this.pipe.getHolder();
            PipeEventFluid.TryInsert tryInsert = PipeFlowFluids.this.routingTryInsert;
            if (tryInsert == null) {
               tryInsert = new PipeEventFluid.TryInsert(holder, PipeFlowFluids.this, this.part.face, fluidStack);
               PipeFlowFluids.this.routingTryInsert = tryInsert;
            } else {
               tryInsert.prepare(this.part.face, fluidStack);
            }

            holder.fireEvent(tryInsert);
            if (tryInsert.isCanceled()) {
               return 0;
            }

            if (!PipeFlowFluids.this.currentFluid.isEmpty() && !FluidStack.isSameFluidSameComponents(PipeFlowFluids.this.currentFluid, fluidStack)) {
               return 0;
            }

            // Fabric transaction contract: mutations below must be snapshot for rollback, or a simulated insert really stays in the pipe.
            if (PipeFlowFluids.this.currentFluid.isEmpty()) {
               // setFluid touches the whole flow (fluid identity + every section's arrays): snapshot it all.
               PipeFlowFluids.this.transactionFluidState.updateSnapshots(transaction);

               for (PipeFlowFluids.Section s : PipeFlowFluids.this.sections.values()) {
                  s.updateSnapshots(transaction);
               }

               PipeFlowFluids.this.setFluid(fluidStack.copy());
            } else {
               this.updateSnapshots(transaction);
            }

            int filled = this.fill(insertAmount, true);
            if (filled > 0) {
               this.ticksInDirection = -DIRECTION_COOLDOWN;
            }

            return filled;
         } else {
            return 0;
         }
      }

      int extract(int index, FluidStack fluid, int extractAmount, TransactionContext transaction) {
         if (index != 0) {
            return 0;
         }

         if (!this.getCurrentDirection().canOutput()) {
            return 0;
         }

         if (this.part.face != null && !PipeFlowFluids.this.pipe.isConnected(this.part.face)) {
            return 0;
         }

         if (PipeFlowFluids.this.currentFluid.isEmpty() || this.amount <= 0) {
            return 0;
         }

         if (!FluidStack.isSameFluidSameComponents(PipeFlowFluids.this.currentFluid, fluid)) {
            return 0;
         }

         // Fabric transaction contract: a simulated extract must fully roll back on abort, or the fluid is really deleted from the pipe.
         this.updateSnapshots(transaction);
         int drained = this.drainInternal(extractAmount, true);
         if (drained > 0) {
            this.ticksInDirection = DIRECTION_COOLDOWN;
            boolean isEmpty = true;

            for (PipeFlowFluids.Section s2 : PipeFlowFluids.this.sections.values()) {
               if (s2.amount > 0) {
                  isEmpty = false;
                  break;
               }
            }

            if (isEmpty) {
               // setFluid(EMPTY) touches the whole flow: snapshot the rest before clearing.
               PipeFlowFluids.this.transactionFluidState.updateSnapshots(transaction);

               for (PipeFlowFluids.Section s2 : PipeFlowFluids.this.sections.values()) {
                  s2.updateSnapshots(transaction);
               }

               PipeFlowFluids.this.setFluid(FluidStack.EMPTY);
            }
         }

         return drained;
      }
   }
}
