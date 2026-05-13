package net.minecraft.world.level.material;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.InsideBlockEffectType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gamerules.GameRules;

public abstract class WaterFluid extends FlowingFluid {
  public Fluid getFlowing() {
    return Fluids.FLOWING_WATER;
  }
  
  public Fluid getSource() {
    return Fluids.WATER;
  }
  
  public Item getBucket() {
    return Items.WATER_BUCKET;
  }
  
  public void animateTick(Level level, BlockPos pos, FluidState fluidState, RandomSource random) {
    if (!fluidState.isSource() && !((Boolean)fluidState.getValue(FALLING))) {
      if (random.nextInt(64) == 0)
        level.playLocalSound((double)pos.getX() + 0.5D, (double)pos.getY() + 0.5D, (double)pos.getZ() + 0.5D, SoundEvents.WATER_AMBIENT, SoundSource.AMBIENT, random.nextFloat() * 0.25F + 0.75F, random.nextFloat() + 0.5F, false); 
    } else if (random.nextInt(10) == 0) {
      level.addParticle(ParticleTypes.UNDERWATER, (double)pos.getX() + random.nextDouble(), (double)pos.getY() + random.nextDouble(), (double)pos.getZ() + random.nextDouble(), 0.0D, 0.0D, 0.0D);
    } 
  }
  
  public ParticleOptions getDripParticle() {
    return ParticleTypes.DRIPPING_WATER;
  }
  
  protected boolean canConvertToSource(ServerLevel level) {
    return level.getGameRules().get(GameRules.WATER_SOURCE_CONVERSION);
  }
  
  protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
    BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
    Block.dropResources(state, level, pos, blockEntity);
  }
  
  protected void entityInside(Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier) {
    effectApplier.apply(InsideBlockEffectType.EXTINGUISH);
  }
  
  public int getSlopeFindDistance(LevelReader level) {
    return 4;
  }
  
  public BlockState createLegacyBlock(FluidState fluidState) {
    return Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, Integer.valueOf(getLegacyLevel(fluidState)));
  }
  
  public boolean isSame(Fluid other) {
    return (other == Fluids.WATER || other == Fluids.FLOWING_WATER);
  }
  
  public int getDropOff(LevelReader level) {
    return 1;
  }
  
  public int getTickDelay(LevelReader level) {
    return 5;
  }
  
  public boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid other, Direction direction) {
    return (direction == Direction.DOWN && !other.is(FluidTags.WATER));
  }
  
  protected float getExplosionResistance() {
    return 100.0F;
  }
  
  public Optional<SoundEvent> getPickupSound() {
    return Optional.of(SoundEvents.BUCKET_FILL);
  }
  
  public static class Source extends WaterFluid {
    public int getAmount(FluidState fluidState) {
      return 8;
    }
    
    public boolean isSource(FluidState fluidState) {
      return true;
    }
  }
  
  public static class Flowing extends WaterFluid {
    protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
      super.createFluidStateDefinition(builder);
      builder.add(LEVEL);
    }
    
    public int getAmount(FluidState fluidState) {
      return (Integer)fluidState.getValue(LEVEL);
    }
    
    public boolean isSource(FluidState fluidState) {
      return false;
    }
  }
}
