package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.redstone.ExperimentalRedstoneUtils;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class LeverBlock extends FaceAttachedHorizontalDirectionalBlock {
  public static final MapCodec<LeverBlock> CODEC = simpleCodec(LeverBlock::new);
  
  public MapCodec<LeverBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
  
  private final Function<BlockState, VoxelShape> shapes;
  
  protected LeverBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, Boolean.valueOf(false)).setValue(FACE, AttachFace.WALL));
    this.shapes = makeShapes();
  }
  
  private Function<BlockState, VoxelShape> makeShapes() {
    Map<AttachFace, Map<Direction, VoxelShape>> attachFace = Shapes.rotateAttachFace(Block.boxZ(6.0D, 8.0D, 10.0D, 16.0D));
    return getShapeForEachState(state -> ((Map)attachFace.get(state.getValue(FACE))).get(state.getValue(FACING)), new Property[] { POWERED });
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return this.shapes.apply(state);
  }
  
  protected InteractionResult useWithoutItem(BlockState stateBefore, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if (level.isClientSide()) {
      BlockState stateAfter = stateBefore.cycle(POWERED);
      if ((Boolean)stateAfter.getValue(POWERED))
        makeParticle(stateAfter, level, pos, 1.0F); 
    } else {
      pull(stateBefore, level, pos, null);
    } 
    return InteractionResult.SUCCESS;
  }
  
  protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> onHit) {
    if (explosion.canTriggerBlocks())
      pull(state, level, pos, null); 
    super.onExplosionHit(state, level, pos, explosion, onHit);
  }
  
  public void pull(BlockState state, Level level, BlockPos pos, Player player) {
    state = state.cycle(POWERED);
    level.setBlock(pos, state, 3);
    updateNeighbours(state, level, pos);
    playSound(player, level, pos, state);
    level.gameEvent(player, (Boolean)state.getValue(POWERED) ? GameEvent.BLOCK_ACTIVATE : GameEvent.BLOCK_DEACTIVATE, pos);
  }
  
  protected static void playSound(Player player, LevelAccessor level, BlockPos pos, BlockState stateAfter) {
    float pitch = (Boolean)stateAfter.getValue(POWERED) ? 0.6F : 0.5F;
    level.playSound(player, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3F, pitch);
  }
  
  private static void makeParticle(BlockState state, LevelAccessor level, BlockPos pos, float scale) {
    Direction opposite = ((Direction)state.getValue(FACING)).getOpposite();
    Direction oppositeConnect = getConnectedDirection(state).getOpposite();
    double x = (double)pos.getX() + 0.5D + 0.1D * (double)opposite.getStepX() + 0.2D * (double)oppositeConnect.getStepX();
    double y = (double)pos.getY() + 0.5D + 0.1D * (double)opposite.getStepY() + 0.2D * (double)oppositeConnect.getStepY();
    double z = (double)pos.getZ() + 0.5D + 0.1D * (double)opposite.getStepZ() + 0.2D * (double)oppositeConnect.getStepZ();
    level.addParticle(new DustParticleOptions(16711680, scale), x, y, z, 0.0D, 0.0D, 0.0D);
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if ((Boolean)state.getValue(POWERED) && random.nextFloat() < 0.25F)
      makeParticle(state, level, pos, 0.5F); 
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    if (!movedByPiston && (Boolean)state.getValue(POWERED))
      updateNeighbours(state, level, pos); 
  }
  
  protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    if ((Boolean)state.getValue(POWERED) && getConnectedDirection(state) == direction)
      return 15; 
    return 0;
  }
  
  protected boolean isSignalSource(BlockState state) {
    return true;
  }
  
  protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
    return (Boolean)state.getValue(POWERED) ? 15 : 0;
  }
  
  private void updateNeighbours(BlockState state, Level level, BlockPos pos) {
    Direction front = getConnectedDirection(state).getOpposite();
    Orientation orientation = ExperimentalRedstoneUtils.initialOrientation(level, front, front.getAxis().isHorizontal() ? Direction.UP : (Direction)state.getValue(FACING));
    level.updateNeighborsAt(pos, this, orientation);
    level.updateNeighborsAt(pos.relative(front), this, orientation);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACE, FACING, POWERED);
  }
}
