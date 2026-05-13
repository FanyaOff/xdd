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
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.InsideBlockEffectType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gamerules.GameRules;

public abstract class LavaFluid extends FlowingFluid {
  public static final int LIGHT_EMISSION = 15;
  
  public static final float MIN_LEVEL_CUTOFF = 0.44444445F;
  
  public Fluid getFlowing() {
    return Fluids.FLOWING_LAVA;
  }
  
  public Fluid getSource() {
    return Fluids.LAVA;
  }
  
  public Item getBucket() {
    return Items.LAVA_BUCKET;
  }
  
  public void animateTick(Level level, BlockPos pos, FluidState fluidState, RandomSource random) {
    BlockPos above = pos.above();
    if (level.getBlockState(above).isAir() && !level.getBlockState(above).isSolidRender()) {
      if (random.nextInt(100) == 0) {
        double xx = (double)pos.getX() + random.nextDouble();
        double yy = (double)pos.getY() + 1.0D;
        double zz = (double)pos.getZ() + random.nextDouble();
        level.addParticle(ParticleTypes.LAVA, xx, yy, zz, 0.0D, 0.0D, 0.0D);
        level.playLocalSound(xx, yy, zz, SoundEvents.LAVA_POP, SoundSource.AMBIENT, 0.2F + random.nextFloat() * 0.2F, 0.9F + random.nextFloat() * 0.15F, false);
      } 
      if (random.nextInt(200) == 0)
        level.playLocalSound((double)pos.getX(), (double)pos.getY(), (double)pos.getZ(), SoundEvents.LAVA_AMBIENT, SoundSource.AMBIENT, 0.2F + random.nextFloat() * 0.2F, 0.9F + random.nextFloat() * 0.15F, false); 
    } 
  }
  
  public void randomTick(ServerLevel level, BlockPos pos, FluidState fluidState, RandomSource random) {
    if (!level.canSpreadFireAround(pos))
      return; 
    int passes = random.nextInt(3);
    if (passes > 0) {
      BlockPos testPos = pos;
      for (int pass = 0; pass < passes; pass++) {
        testPos = testPos.offset(random.nextInt(3) - 1, 1, random.nextInt(3) - 1);
        if (!level.isLoaded(testPos))
          return; 
        BlockState blockState = level.getBlockState(testPos);
        if (blockState.isAir()) {
          if (hasFlammableNeighbours(level, testPos)) {
            level.setBlockAndUpdate(testPos, BaseFireBlock.getState(level, testPos));
            return;
          } 
        } else if (blockState.blocksMotion()) {
          return;
        } 
      } 
    } else {
      for (int i = 0; i < 3; i++) {
        BlockPos testPos = pos.offset(random.nextInt(3) - 1, 0, random.nextInt(3) - 1);
        if (!level.isLoaded(testPos))
          return; 
        if (level.isEmptyBlock(testPos.above()) && isFlammable(level, testPos))
          level.setBlockAndUpdate(testPos.above(), BaseFireBlock.getState(level, testPos)); 
      } 
    } 
  }
  
  protected void entityInside(Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier) {
    effectApplier.apply(InsideBlockEffectType.CLEAR_FREEZE);
    effectApplier.apply(InsideBlockEffectType.LAVA_IGNITE);
    effectApplier.runAfter(InsideBlockEffectType.LAVA_IGNITE, Entity::lavaHurt);
  }
  
  private boolean hasFlammableNeighbours(LevelReader level, BlockPos pos) {
    for (Direction direction : Direction.values()) {
      if (isFlammable(level, pos.relative(direction)))
        return true; 
    } 
    return false;
  }
  
  private boolean isFlammable(LevelReader level, BlockPos pos) {
    if (level.isInsideBuildHeight(pos.getY()) && !level.hasChunkAt(pos))
      return false; 
    return level.getBlockState(pos).ignitedByLava();
  }
  
  public ParticleOptions getDripParticle() {
    return ParticleTypes.DRIPPING_LAVA;
  }
  
  protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
    fizz(level, pos);
  }
  
  public int getSlopeFindDistance(LevelReader level) {
    return isFastLava(level) ? 4 : 2;
  }
  
  public BlockState createLegacyBlock(FluidState fluidState) {
    return Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, Integer.valueOf(getLegacyLevel(fluidState)));
  }
  
  public boolean isSame(Fluid other) {
    return (other == Fluids.LAVA || other == Fluids.FLOWING_LAVA);
  }
  
  public int getDropOff(LevelReader level) {
    return isFastLava(level) ? 1 : 2;
  }
  
  public boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid other, Direction direction) {
    return (state.getHeight(level, pos) >= 0.44444445F && other.is(FluidTags.WATER));
  }
  
  public int getTickDelay(LevelReader level) {
    return isFastLava(level) ? 10 : 30;
  }
  
  public int getSpreadDelay(Level level, BlockPos pos, FluidState oldFluidState, FluidState newFluidState) {
    int result = getTickDelay(level);
    if (!oldFluidState.isEmpty() && !newFluidState.isEmpty() && !((Boolean)oldFluidState.getValue(FALLING)) && !((Boolean)newFluidState.getValue(FALLING)) && newFluidState.getHeight(level, pos) > oldFluidState.getHeight(level, pos) && level.getRandom().nextInt(4) != 0)
      result *= 4; 
    return result;
  }
  
  private void fizz(LevelAccessor level, BlockPos pos) {
    level.levelEvent(1501, pos, 0);
  }
  
  protected boolean canConvertToSource(ServerLevel level) {
    return level.getGameRules().get(GameRules.LAVA_SOURCE_CONVERSION);
  }
  
  protected void spreadTo(LevelAccessor level, BlockPos pos, BlockState state, Direction direction, FluidState target) {
    if (direction == Direction.DOWN) {
      FluidState fluidState = level.getFluidState(pos);
      if (is(FluidTags.LAVA) && fluidState.is(FluidTags.WATER)) {
        if (state.getBlock() instanceof LiquidBlock)
          level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3); 
        fizz(level, pos);
        return;
      } 
    } 
    super.spreadTo(level, pos, state, direction, target);
  }
  
  protected boolean isRandomlyTicking() {
    return true;
  }
  
  protected float getExplosionResistance() {
    return 100.0F;
  }
  
  public Optional<SoundEvent> getPickupSound() {
    return Optional.of(SoundEvents.BUCKET_FILL_LAVA);
  }
  
  private static boolean isFastLava(LevelReader level) {
    return level.environmentAttributes().getDimensionValue(EnvironmentAttributes.FAST_LAVA);
  }
  
  public static class Source extends LavaFluid {
    public int getAmount(FluidState fluidState) {
      return 8;
    }
    
    public boolean isSource(FluidState fluidState) {
      return true;
    }
  }
  
  public static class Flowing extends LavaFluid {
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
