package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.DaylightDetectorBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DaylightDetectorBlock extends BaseEntityBlock {
  public static final MapCodec<DaylightDetectorBlock> CODEC = simpleCodec(DaylightDetectorBlock::new);
  
  public MapCodec<DaylightDetectorBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty POWER = BlockStateProperties.POWER;
  
  public static final BooleanProperty INVERTED = BlockStateProperties.INVERTED;
  
  private static final VoxelShape SHAPE = Block.column(16.0D, 0.0D, 6.0D);
  
  public DaylightDetectorBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(POWER, Integer.valueOf(0)).setValue(INVERTED, Boolean.valueOf(false)));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  protected boolean useShapeForLightOcclusion(BlockState state) {
    return true;
  }
  
  private static void updateSignalStrength(BlockState state, Level level, BlockPos pos) {
    int target = level.getEffectiveSkyBrightness(pos);
    float sunAngle = level.environmentAttributes().<Float>getValue(EnvironmentAttributes.SUN_ANGLE, pos) * 0.017453292F;
    boolean isInverted = (Boolean)state.getValue(INVERTED);
    if (isInverted) {
      target = 15 - target;
    } else if (target > 0) {
      float offset = (sunAngle < 3.1415927F) ? 0.0F : 6.2831855F;
      sunAngle += (offset - sunAngle) * 0.2F;
      target = Math.round((float)target * Mth.cos((double)sunAngle));
    } 
    target = Mth.clamp(target, 0, 15);
    if ((Integer)state.getValue(POWER) != target)
      level.setBlock(pos, state.setValue(POWER, Integer.valueOf(target)), 3); 
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if (!player.mayBuild())
      return super.useWithoutItem(state, level, pos, player, hitResult); 
    if (!level.isClientSide()) {
      BlockState newState = state.cycle(INVERTED);
      level.setBlock(pos, newState, 2);
      level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, newState));
      updateSignalStrength(newState, level, pos);
    } 
    return InteractionResult.SUCCESS;
  }
  
  protected boolean isSignalSource(BlockState state) {
    return true;
  }
  
  protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
    return (Integer)state.getValue(POWER);
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new DaylightDetectorBlockEntity(worldPosition, blockState);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    if (!level.isClientSide() && level.dimensionType().hasSkyLight())
      return createTickerHelper(type, BlockEntityTypes.DAYLIGHT_DETECTOR, DaylightDetectorBlock::tickEntity); 
    return null;
  }
  
  private static void tickEntity(Level level, BlockPos blockPos, BlockState blockState, DaylightDetectorBlockEntity blockEntity) {
    if (level.getGameTime() % 20L == 0L)
      updateSignalStrength(blockState, level, blockPos); 
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(POWER, INVERTED);
  }
}
