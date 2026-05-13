package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CropBlock extends VegetationBlock implements BonemealableBlock {
  public static final MapCodec<CropBlock> CODEC = simpleCodec(CropBlock::new);
  
  public static final int MAX_AGE = 7;
  
  public MapCodec<? extends CropBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty AGE = BlockStateProperties.AGE_7;
  
  private static final VoxelShape[] SHAPES = Block.boxes(7, age -> Block.column(16.0D, 0.0D, (double)(2 + age * 2)));
  
  protected CropBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(getAgeProperty(), Integer.valueOf(0)));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPES[getAge(state)];
  }
  
  protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
    return state.is(BlockTags.SUPPORTS_CROPS);
  }
  
  protected IntegerProperty getAgeProperty() {
    return AGE;
  }
  
  public int getMaxAge() {
    return 7;
  }
  
  public int getAge(BlockState state) {
    return (Integer)state.getValue(getAgeProperty());
  }
  
  public BlockState getStateForAge(int age) {
    return defaultBlockState().setValue(getAgeProperty(), Integer.valueOf(age));
  }
  
  public final boolean isMaxAge(BlockState state) {
    return (getAge(state) >= getMaxAge());
  }
  
  protected boolean isRandomlyTicking(BlockState state) {
    return !isMaxAge(state);
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (level.getRawBrightness(pos, 0) >= 9) {
      int age = getAge(state);
      if (age < getMaxAge()) {
        float growthSpeed = getGrowthSpeed(this, level, pos);
        if (random.nextInt((int)(25.0F / growthSpeed) + 1) == 0)
          level.setBlock(pos, getStateForAge(age + 1), 2); 
      } 
    } 
  }
  
  public void growCrops(Level level, BlockPos pos, BlockState state) {
    int age = Math.min(getMaxAge(), getAge(state) + getBonemealAgeIncrease(level));
    level.setBlock(pos, getStateForAge(age), 2);
  }
  
  protected int getBonemealAgeIncrease(Level level) {
    return Mth.nextInt(level.getRandom(), 2, 5);
  }
  
  protected static float getGrowthSpeed(Block type, BlockGetter level, BlockPos pos) {
    float speed = 1.0F;
    BlockPos below = pos.below();
    for (int xx = -1; xx <= 1; xx++) {
      for (int zz = -1; zz <= 1; zz++) {
        float blockSpeed = 0.0F;
        BlockState blockState = level.getBlockState(below.offset(xx, 0, zz));
        if (blockState.is(BlockTags.GROWS_CROPS)) {
          blockSpeed = 1.0F;
          if ((Integer)blockState.getValueOrElse(FarmlandBlock.MOISTURE, Integer.valueOf(0)) > 0)
            blockSpeed = 3.0F; 
        } 
        if (xx != 0 || zz != 0)
          blockSpeed /= 4.0F; 
        speed += blockSpeed;
      } 
    } 
    BlockPos north = pos.north();
    BlockPos south = pos.south();
    BlockPos west = pos.west();
    BlockPos east = pos.east();
    boolean horizontal = (level.getBlockState(west).is(type) || level.getBlockState(east).is(type));
    boolean vertical = (level.getBlockState(north).is(type) || level.getBlockState(south).is(type));
    if (horizontal && vertical) {
      speed /= 2.0F;
    } else {
      boolean diagonal = (level.getBlockState(west.north()).is(type) || 
        level.getBlockState(east.north()).is(type) || 
        level.getBlockState(east.south()).is(type) || 
        level.getBlockState(west.south()).is(type));
      if (diagonal)
        speed /= 2.0F; 
    } 
    return speed;
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    return (hasSufficientLight(level, pos) && super.canSurvive(state, level, pos));
  }
  
  protected static boolean hasSufficientLight(LevelReader level, BlockPos pos) {
    return (level.getRawBrightness(pos, 0) >= 8);
  }
  
  protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (entity instanceof net.minecraft.world.entity.monster.Ravager && serverLevel.getGameRules().get(GameRules.MOB_GRIEFING))
        serverLevel.destroyBlock(pos, true, entity); 
    } 
    super.entityInside(state, level, pos, entity, effectApplier, isPrecise);
  }
  
  protected ItemLike getBaseSeedId() {
    return Items.WHEAT_SEEDS;
  }
  
  protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
    return new ItemStack(getBaseSeedId());
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    return !isMaxAge(state);
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return true;
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    growCrops(level, pos, state);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(AGE);
  }
}
