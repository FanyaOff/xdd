package net.minecraft.world.level.material;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.IdMapper;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class Fluid {
  public static final IdMapper<FluidState> FLUID_STATE_REGISTRY = new IdMapper<>();
  
  protected final StateDefinition<Fluid, FluidState> stateDefinition;
  
  private FluidState defaultFluidState;
  
  private final Holder.Reference<Fluid> builtInRegistryHolder = BuiltInRegistries.FLUID.createIntrusiveHolder(this);
  
  protected Fluid() {
    StateDefinition.Builder<Fluid, FluidState> builder = new StateDefinition.Builder<>(this);
    createFluidStateDefinition(builder);
    this.stateDefinition = builder.create(Fluid::defaultFluidState, FluidState::new);
    registerDefaultState(this.stateDefinition.any());
  }
  
  protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {}
  
  public StateDefinition<Fluid, FluidState> getStateDefinition() {
    return this.stateDefinition;
  }
  
  protected final void registerDefaultState(FluidState state) {
    this.defaultFluidState = state;
  }
  
  public final FluidState defaultFluidState() {
    return this.defaultFluidState;
  }
  
  public abstract Item getBucket();
  
  protected void animateTick(Level level, BlockPos pos, FluidState fluidState, RandomSource random) {}
  
  protected void tick(ServerLevel level, BlockPos pos, BlockState blockState, FluidState fluidState) {}
  
  protected void randomTick(ServerLevel level, BlockPos pos, FluidState fluidState, RandomSource random) {}
  
  protected void entityInside(Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier) {}
  
  protected ParticleOptions getDripParticle() {
    return null;
  }
  
  protected abstract boolean canBeReplacedWith(FluidState paramFluidState, BlockGetter paramBlockGetter, BlockPos paramBlockPos, Fluid paramFluid, Direction paramDirection);
  
  protected abstract Vec3 getFlow(BlockGetter paramBlockGetter, BlockPos paramBlockPos, FluidState paramFluidState);
  
  public abstract int getTickDelay(LevelReader paramLevelReader);
  
  protected boolean isRandomlyTicking() {
    return false;
  }
  
  protected boolean isEmpty() {
    return false;
  }
  
  protected abstract float getExplosionResistance();
  
  public abstract float getHeight(FluidState paramFluidState, BlockGetter paramBlockGetter, BlockPos paramBlockPos);
  
  public abstract float getOwnHeight(FluidState paramFluidState);
  
  protected abstract BlockState createLegacyBlock(FluidState paramFluidState);
  
  public abstract boolean isSource(FluidState paramFluidState);
  
  public abstract int getAmount(FluidState paramFluidState);
  
  public boolean isSame(Fluid other) {
    return (other == this);
  }
  
  @Deprecated
  public boolean is(TagKey<Fluid> tag) {
    return this.builtInRegistryHolder.is(tag);
  }
  
  public abstract VoxelShape getShape(FluidState paramFluidState, BlockGetter paramBlockGetter, BlockPos paramBlockPos);
  
  public AABB getAABB(FluidState state, BlockGetter level, BlockPos pos) {
    if (isEmpty())
      return null; 
    float height = state.getHeight(level, pos);
    return new AABB((double)pos.getX(), (double)pos.getY(), (double)pos.getZ(), (double)pos.getX() + 1.0D, (double)((float)pos.getY() + height), (double)pos.getZ() + 1.0D);
  }
  
  public Optional<SoundEvent> getPickupSound() {
    return Optional.empty();
  }
  
  @Deprecated
  public Holder.Reference<Fluid> builtInRegistryHolder() {
    return this.builtInRegistryHolder;
  }
}
