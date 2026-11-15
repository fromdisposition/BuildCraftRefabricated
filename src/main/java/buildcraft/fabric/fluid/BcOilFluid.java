package buildcraft.fabric.fluid;


import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
//? if >= 1.21.10 {
import net.minecraft.world.entity.InsideBlockEffectApplier;
//?}
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
//? if >= 26.4 {
/*import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
*///?}
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

//? if >= 26.4 {
/*public class BcOilFluid extends FlowingFluid implements BcFluidPhysicsHost {
*///?} else {
public abstract class BcOilFluid extends FlowingFluid implements BcFluidPhysicsHost {
//?}
   protected final BcOilFluid.Holder holder;

   //? if >= 26.4 {
   /*public BcOilFluid(BcOilFluid.Holder holder) {
      super(properties(holder));
      this.holder = holder;
   }

   private static Fluid.Properties properties(BcOilFluid.Holder holder) {
      boolean gaseous = holder.props.gaseous();
      Fluid.Properties properties = Fluid.Properties.of()
         .bucketItem(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("buildcraftenergy", holder.regName + "_bucket")))
         .soundEvent(SoundEvents.BUCKET_FILL)
         .explosionResistance(100.0F)
         .fogType(net.minecraft.world.level.material.FogType.WATER)
         .useCameraPositionForFogDetection()
         .drag(gaseous ? 1.0F : 0.8F)
         .fallDistanceMultiplier(gaseous ? 1.0F : 0.0F);
      if (!gaseous) {
         properties.canDrownIn().allowMovingDown();
      }
      return properties;
   }

   @Override
   public double getFlowScale(Level level) {
      if (this.holder.props.gaseous()) {
         return 0.0;
      }
      double viscosity = this.holder.props.viscosity();
      return viscosity > 1000 ? 0.014 * 1000.0 / viscosity : 0.014;
   }
   *///?} else {
   protected BcOilFluid(BcOilFluid.Holder holder) {
      this.holder = holder;
   }
   //?}

   @Override
   public BcOilFluid.Holder holder() {
      return this.holder;
   }

   @Override
   public FlowingFluid self() {
      return this;
   }

   int spreadDelay(ServerLevel level, BlockPos pos, FluidState oldState, FluidState newState) {
      return super.getSpreadDelay(level, pos, oldState, newState);
   }

   //? if < 26.4 {
   @Override
   public Fluid getFlowing() {
      return this.holder.flowing;
   }

   @Override
   public Fluid getSource() {
      return this.holder.still;
   }

   @Override
   public Item getBucket() {
      return this.holder.bucket;
   }
   //?}

   //? if >= 1.21.10 {
   @Override
   protected boolean canConvertToSource(ServerLevel level) {
      return false;
   }
   //?} else {
   /*protected boolean canConvertToSource(Level level) {
      return false;
   }
   *///?}

   @Override
   protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
      BlockPos adjacent = this.holder.props.gaseous() ? pos.above() : pos.below();
      FluidState adjacentFluid = level.getFluidState(adjacent);
      if (!adjacentFluid.isEmpty() && this.isSameFluid(adjacentFluid.getType())) {
         level.destroyBlock(adjacent, false);
      }
   }

   @Override
   public int getSlopeFindDistance(LevelReader level) {
      return this.holder.props.slopeFindDistance();
   }

   @Override
   public int getDropOff(LevelReader level) {
      return this.holder.props.dropOff();
   }

   @Override
   public int getTickDelay(LevelReader level) {
      return this.holder.props.tickDelay();
   }

   @Override
   public BlockState createLegacyBlock(FluidState state) {
      return this.holder.block.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
   }

   public boolean isSameFluid(Fluid fluid) {
      return fluid == this.holder.still || fluid == this.holder.flowing;
   }

   //? if < 26.4 {
   @Override
   public boolean isSame(Fluid fluid) {
      return this.isSameFluid(fluid);
   }
   //?}

   @Override
   protected float getExplosionResistance() {
      return 100.0F;
   }

   //? if >= 26.4 {
   /*@Override
   public boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState other, Direction direction) {
      Fluid fluid = other.getType();
   *///?} else {
   @Override
   public boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid fluid, Direction direction) {
   //?}
      if (BcFluidUtil.isVanillaWater(state)) {
         return false;
      }

      // Own sources must not be replaced or a column eats itself downward and never spreads sideways; own
      // flowing states stay replaceable because BcGaseousFluidPhysics moves gas up by replacing them.
      if (!state.isEmpty() && this.isSameFluid(state.getType()) && state.isSource()) {
         return false;
      }

      return !state.isEmpty() && !this.isSameFluid(state.getType()) ? false : this.isSameFluid(fluid);
   }

   //? if < 26.4 {
   @Override
   public Optional<SoundEvent> getPickupSound() {
      return Optional.of(SoundEvents.BUCKET_FILL);
   }
   //?}

   //? if >= 1.21.10 {
   @Override
   protected void entityInside(Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier) {
      BcFluidEntityEffects.apply(this.holder, entity);
   }
   //?} else {
   /*protected void entityInside(Level level, BlockPos pos, Entity entity) {
      BcFluidEntityEffects.apply(this.holder, entity);
   }
   *///?}

   //? if >= 1.21.10 {
   @Override
   public void tick(ServerLevel level, BlockPos pos, BlockState state, FluidState fluidState) {
      if (this.holder.props.gaseous()) {
         BcGaseousFluidPhysics.tick(this, level, pos, state, fluidState);
      } else {
         BcLiquidFluidPhysics.tickBeforeVanilla(this, level, pos);
         super.tick(level, pos, state, fluidState);
      }
   }

   @Override
   protected void spread(ServerLevel level, BlockPos pos, BlockState state, FluidState fluidState) {
      if (this.holder.props.gaseous()) {
         BcGaseousFluidPhysics.spread(this, level, pos, state, fluidState);
      } else {
         super.spread(level, pos, state, fluidState);
      }
   }
   //?} else {
   /*public void tick(Level level, BlockPos pos, FluidState fluidState) {
      ServerLevel serverLevel = (ServerLevel) level;
      BlockState state = level.getBlockState(pos);
      if (this.holder.props.gaseous()) {
         BcGaseousFluidPhysics.tick(this, serverLevel, pos, state, fluidState);
      } else {
         BcLiquidFluidPhysics.tickBeforeVanilla(this, serverLevel, pos);
         super.tick(level, pos, fluidState);
      }
   }

   protected void spread(Level level, BlockPos pos, FluidState fluidState) {
      if (this.holder.props.gaseous()) {
         BcGaseousFluidPhysics.spread(this, (ServerLevel) level, pos, level.getBlockState(pos), fluidState);
      } else {
         super.spread(level, pos, fluidState);
      }
   }
   *///?}

   @Override
   public void spreadTo(LevelAccessor level, BlockPos pos, BlockState state, Direction direction, FluidState target) {
      if (BcLiquidFluidPhysics.blocksSpreadInto(state, state.getFluidState())) {
         return;
      }

      if (!BcLiquidFluidPhysics.displacesWaterAt(this, state, level, pos, target)) {
         super.spreadTo(level, pos, state, direction, target);
      }
   }

   @Override
   public Map<Direction, FluidState> getSpread(ServerLevel level, BlockPos pos, BlockState state) {
      Map<Direction, FluidState> result;
      if (this.holder.props.gaseous()) {
         result = BcGaseousFluidPhysics.getSpread(this, level, pos, state);
      } else {
         Map<Direction, FluidState> map = new EnumMap<>(super.getSpread(level, pos, state));
         result = BcLiquidFluidPhysics.enhanceSpread(this, level, pos, state, map);
      }

      return result;
   }

   @Override
   public FluidState getNewLiquid(ServerLevel level, BlockPos pos, BlockState state) {
      if (this.holder.props.gaseous()) {
         return BcGaseousFluidPhysics.getNewLiquid(this, level, pos, state);
      }

      if (BcFluidUtil.isVanillaWater(state.getFluidState())) {
         return Fluids.EMPTY.defaultFluidState();
      }

      return super.getNewLiquid(level, pos, state);
   }

   //? if < 1.21.10 {
   /*// 1.21.1's FlowingFluid takes a Level here; route it to the ServerLevel versions above (fluids only spread server-side).
   @Override
   protected Map<Direction, FluidState> getSpread(Level level, BlockPos pos, BlockState state) {
      return this.getSpread((ServerLevel) level, pos, state);
   }

   @Override
   protected FluidState getNewLiquid(Level level, BlockPos pos, BlockState state) {
      return this.getNewLiquid((ServerLevel) level, pos, state);
   }
   *///?}

   @Override
   public float getHeight(FluidState fluidState, BlockGetter level, BlockPos pos) {
      return this.holder.props.gaseous() ? BcGaseousFluidPhysics.getHeight(fluidState, level, pos) : super.getHeight(fluidState, level, pos);
   }

   @Override
   public VoxelShape getShape(FluidState state, BlockGetter level, BlockPos pos) {
      return this.holder.props.gaseous() ? BcGaseousFluidPhysics.getShape(state, level, pos, this) : super.getShape(state, level, pos);
   }

   @Override
   public Vec3 getFlow(BlockGetter level, BlockPos pos, FluidState fluidState) {
      if (this.holder.props.gaseous()) {
         return BcGaseousFluidPhysics.getFlow(level, pos, fluidState);
      }

      Vec3 flow = super.getFlow(level, pos, fluidState);
      if (this.holder.props.viscosity() > 1000) {
         flow = flow.scale(1000.0 / this.holder.props.viscosity());
      }

      return flow;
   }

   //? if < 26.4 {
   public static final class Flowing extends BcOilFluid {
      public Flowing(BcOilFluid.Holder holder) {
         super(holder);
      }

      @Override
      protected void createFluidStateDefinition(Builder<Fluid, FluidState> builder) {
         super.createFluidStateDefinition(builder);
         builder.add(new Property[]{LEVEL});
      }

      @Override
      public int getAmount(FluidState state) {
         return state.getValue(LEVEL);
      }

      @Override
      public boolean isSource(FluidState state) {
         return false;
      }
   }
   //?}

   public static final class Holder {
      public BcFluidWorldProperties props;
      public final String regName;
      public Fluid still;
      public Fluid flowing;
      public Block block;
      public Item bucket;
      private boolean sealed;
      private final String baseName;
      private final int heat;
      private final int baseDensity;
      private final int baseViscosity;
      private final int boilPoint;
      private final int baseSpread;
      private final int stickyFlag;
      private final int flammableFlag;
      private final int texLight;
      private final int texDark;

      public Holder(
         BcFluidWorldProperties props,
         String baseName,
         int heat,
         int baseDensity,
         int baseViscosity,
         int boilPoint,
         int baseSpread,
         int texLight,
         int texDark,
         int stickyFlag,
         int flammableFlag
      ) {
         this.props = props;
         this.baseName = baseName;
         this.heat = heat;
         this.baseDensity = baseDensity;
         this.baseViscosity = baseViscosity;
         this.boilPoint = boilPoint;
         this.baseSpread = baseSpread;
         this.texLight = texLight;
         this.texDark = texDark;
         this.stickyFlag = stickyFlag;
         this.flammableFlag = flammableFlag;
         this.regName = BcFluidWorldProperties.regName(baseName, heat);
      }

      public void reapplyConfig(boolean stickyEnabled, boolean flammableEnabled) {
         boolean wasFlammable = this.props.flammable();
         BcFluidWorldProperties newProps = BcFluidWorldProperties.compute(
            this.baseName,
            this.heat,
            this.baseDensity,
            this.baseViscosity,
            this.boilPoint,
            this.baseSpread,
            this.texLight,
            this.texDark,
            stickyEnabled,
            this.stickyFlag,
            flammableEnabled,
            this.flammableFlag
         );
         this.props = newProps;
         if (newProps.flammable() && !wasFlammable && this.block != null) {
            net.fabricmc.fabric.api.registry.FlammableBlockRegistry.getDefaultInstance().add(this.block, 200, 200);
         }
      }

      public void seal() {
         if (this.sealed) {
            throw new IllegalStateException("Holder already sealed: " + this.regName);
         }

         Objects.requireNonNull(this.still, "still");
         Objects.requireNonNull(this.flowing, "flowing");
         Objects.requireNonNull(this.block, "block");
         Objects.requireNonNull(this.bucket, "bucket");
         this.sealed = true;
      }
   }

   //? if < 26.4 {
   public static final class Source extends BcOilFluid {
      public Source(BcOilFluid.Holder holder) {
         super(holder);
      }

      @Override
      public int getAmount(FluidState state) {
         return 8;
      }

      @Override
      public boolean isSource(FluidState state) {
         return true;
      }
   }
   //?}
}
