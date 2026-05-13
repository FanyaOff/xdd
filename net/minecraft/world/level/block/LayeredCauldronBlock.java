package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.cauldron.CauldronInteractions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.InsideBlockEffectType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class LayeredCauldronBlock extends AbstractCauldronBlock {
  public static final MapCodec<LayeredCauldronBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        Biome.Precipitation.CODEC.fieldOf("precipitation").forGetter(b -> b.precipitationType), (App)
        CauldronInteractions.CODEC.fieldOf("interactions").forGetter(b -> b.interactions), 
        (App)propertiesCodec())
      .apply((Applicative)i, LayeredCauldronBlock::new));
  
  public static final int MIN_FILL_LEVEL = 1;
  
  public static final int MAX_FILL_LEVEL = 3;
  
  public MapCodec<LayeredCauldronBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty LEVEL = BlockStateProperties.LEVEL_CAULDRON;
  
  private static final int BASE_CONTENT_HEIGHT = 6;
  
  private static final double HEIGHT_PER_LEVEL = 3.0D;
  
  private static final VoxelShape[] FILLED_SHAPES = Util.make(() -> Block.boxes(2, level -> Shapes.or(AbstractCauldronBlock.SHAPE, Block.column(12.0D, 4.0D, getPixelContentHeight(level + 1)))));
  
  private final Biome.Precipitation precipitationType;
  
  public LayeredCauldronBlock(Biome.Precipitation precipitationType, CauldronInteraction.Dispatcher interactionMap, BlockBehaviour.Properties properties) {
    super(properties, interactionMap);
    this.precipitationType = precipitationType;
    registerDefaultState(this.stateDefinition.any().setValue(LEVEL, Integer.valueOf(1)));
  }
  
  public boolean isFull(BlockState state) {
    return ((Integer)state.getValue(LEVEL) == 3);
  }
  
  protected boolean canReceiveStalactiteDrip(Fluid fluid) {
    return (fluid == Fluids.WATER && this.precipitationType == Biome.Precipitation.RAIN);
  }
  
  protected double getContentHeight(BlockState state) {
    return getPixelContentHeight(((Integer)state.getValue(LEVEL)).intValue()) / 16.0D;
  }
  
  private static double getPixelContentHeight(int level) {
    return 6.0D + (double)level * 3.0D;
  }
  
  protected VoxelShape getEntityInsideCollisionShape(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
    return FILLED_SHAPES[(Integer)state.getValue(LEVEL) - 1];
  }
  
  protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      BlockPos blockPos = pos.immutable();
      effectApplier.runBefore(InsideBlockEffectType.EXTINGUISH, e -> {
            if (e.isOnFire() && e.mayInteract(serverLevel, blockPos))
              handleEntityOnFireInside(state, level, blockPos); 
          });
    } 
    effectApplier.apply(InsideBlockEffectType.EXTINGUISH);
  }
  
  private void handleEntityOnFireInside(BlockState state, Level level, BlockPos pos) {
    if (this.precipitationType == Biome.Precipitation.SNOW) {
      lowerFillLevel(Blocks.WATER_CAULDRON.defaultBlockState().setValue(LEVEL, state.getValue(LEVEL)), level, pos);
    } else {
      lowerFillLevel(state, level, pos);
    } 
  }
  
  public static void lowerFillLevel(BlockState state, Level level, BlockPos pos) {
    int newLevel = (Integer)state.getValue(LEVEL) - 1;
    BlockState newState = (newLevel == 0) ? Blocks.CAULDRON.defaultBlockState() : state.setValue(LEVEL, Integer.valueOf(newLevel));
    level.setBlockAndUpdate(pos, newState);
    level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(newState));
  }
  
  public void handlePrecipitation(BlockState state, Level level, BlockPos pos, Biome.Precipitation precipitation) {
    if (!CauldronBlock.shouldHandlePrecipitation(level, precipitation) || (Integer)state.getValue(LEVEL) == 3 || precipitation != this.precipitationType)
      return; 
    BlockState newState = state.cycle(LEVEL);
    level.setBlockAndUpdate(pos, newState);
    level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(newState));
  }
  
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    return (Integer)state.getValue(LEVEL);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(LEVEL);
  }
  
  protected void receiveStalactiteDrip(BlockState state, Level level, BlockPos pos, Fluid fluid) {
    if (isFull(state))
      return; 
    BlockState newState = state.setValue(LEVEL, Integer.valueOf((Integer)state.getValue(LEVEL) + 1));
    level.setBlockAndUpdate(pos, newState);
    level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(newState));
    level.levelEvent(1047, pos, 0);
  }
}
