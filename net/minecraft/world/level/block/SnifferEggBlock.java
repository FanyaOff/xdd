package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SnifferEggBlock extends Block {
  public static final MapCodec<SnifferEggBlock> CODEC = simpleCodec(SnifferEggBlock::new);
  
  public static final int MAX_HATCH_LEVEL = 2;
  
  public MapCodec<SnifferEggBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty HATCH = BlockStateProperties.HATCH;
  
  private static final int REGULAR_HATCH_TIME_TICKS = 24000;
  
  private static final int BOOSTED_HATCH_TIME_TICKS = 12000;
  
  private static final int RANDOM_HATCH_OFFSET_TICKS = 300;
  
  private static final VoxelShape SHAPE = Block.column(14.0D, 12.0D, 0.0D, 16.0D);
  
  public SnifferEggBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(HATCH, Integer.valueOf(0)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(HATCH);
  }
  
  public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  public int getHatchLevel(BlockState state) {
    return (Integer)state.getValue(HATCH);
  }
  
  private boolean isReadyToHatch(BlockState state) {
    return (getHatchLevel(state) == 2);
  }
  
  public void tick(BlockState state, ServerLevel level, BlockPos position, RandomSource random) {
    if (!isReadyToHatch(state)) {
      level.playSound(null, position, SoundEvents.SNIFFER_EGG_CRACK, SoundSource.BLOCKS, 0.7F, 0.9F + random.nextFloat() * 0.2F);
      level.setBlock(position, state.setValue(HATCH, Integer.valueOf(getHatchLevel(state) + 1)), 2);
      return;
    } 
    level.playSound(null, position, SoundEvents.SNIFFER_EGG_HATCH, SoundSource.BLOCKS, 0.7F, 0.9F + random.nextFloat() * 0.2F);
    level.destroyBlock(position, false);
    Sniffer sniffer = EntityTypes.SNIFFER.create(level, EntitySpawnReason.BREEDING);
    if (sniffer != null) {
      Vec3 spawnAt = Vec3.atCenterOf(position);
      sniffer.setBaby(true);
      sniffer.snapTo(spawnAt.x(), spawnAt.y(), spawnAt.z(), Mth.wrapDegrees(level.getRandom().nextFloat() * 360.0F), 0.0F);
      level.addFreshEntity(sniffer);
    } 
  }
  
  public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    boolean boosted = hatchBoost(level, pos);
    if (!level.isClientSide() && boosted)
      level.levelEvent(3009, pos, 0); 
    int hatchTime = boosted ? 12000 : 24000;
    int progressionTickDelay = hatchTime / 3;
    level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(state));
    level.scheduleTick(pos, this, progressionTickDelay + level.getRandom().nextInt(300));
  }
  
  public boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
  
  public static boolean hatchBoost(BlockGetter level, BlockPos pos) {
    return level.getBlockState(pos.below()).is(BlockTags.SNIFFER_EGG_HATCH_BOOST);
  }
}
