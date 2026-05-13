package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.redstone.ExperimentalRedstoneUtils;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ButtonBlock extends FaceAttachedHorizontalDirectionalBlock {
  public static final MapCodec<ButtonBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        BlockSetType.CODEC.fieldOf("block_set_type").forGetter(b -> b.type), 
        (App)Codec.intRange(1, 1024).fieldOf("ticks_to_stay_pressed").forGetter(b -> b.ticksToStayPressed), 
        (App)propertiesCodec())
      .apply((Applicative)i, ButtonBlock::new));
  
  public MapCodec<ButtonBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
  
  private final BlockSetType type;
  
  private final int ticksToStayPressed;
  
  private final Function<BlockState, VoxelShape> shapes;
  
  protected ButtonBlock(BlockSetType type, int ticksToStayPressed, BlockBehaviour.Properties properties) {
    super(properties.sound(type.soundType()));
    this.type = type;
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, Boolean.valueOf(false)).setValue(FACE, AttachFace.WALL));
    this.ticksToStayPressed = ticksToStayPressed;
    this.shapes = makeShapes();
  }
  
  private Function<BlockState, VoxelShape> makeShapes() {
    VoxelShape pressedShaper = Block.cube(14.0D);
    VoxelShape unpressedShaper = Block.cube(12.0D);
    Map<AttachFace, Map<Direction, VoxelShape>> attachFace = Shapes.rotateAttachFace(Block.boxZ(6.0D, 4.0D, 8.0D, 16.0D));
    return getShapeForEachState(state -> Shapes.join((VoxelShape)((Map)
          attachFace.get(state.getValue(FACE))).get(state.getValue(FACING)), 
          (Boolean)state.getValue(POWERED) ? pressedShaper : unpressedShaper, BooleanOp.ONLY_FIRST));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return this.shapes.apply(state);
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if ((Boolean)state.getValue(POWERED))
      return InteractionResult.CONSUME; 
    press(state, level, pos, player);
    return InteractionResult.SUCCESS;
  }
  
  protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> onHit) {
    if (explosion.canTriggerBlocks() && !((Boolean)state.getValue(POWERED)))
      press(state, level, pos, null); 
    super.onExplosionHit(state, level, pos, explosion, onHit);
  }
  
  public void press(BlockState state, Level level, BlockPos pos, Player player) {
    level.setBlock(pos, state.setValue(POWERED, Boolean.valueOf(true)), 3);
    updateNeighbours(state, level, pos);
    level.scheduleTick(pos, this, this.ticksToStayPressed);
    playSound(player, level, pos, true);
    level.gameEvent(player, GameEvent.BLOCK_ACTIVATE, pos);
  }
  
  protected void playSound(Player player, LevelAccessor level, BlockPos pos, boolean pressed) {
    level.playSound(pressed ? player : null, pos, getSound(pressed), SoundSource.BLOCKS);
  }
  
  protected SoundEvent getSound(boolean pressed) {
    return pressed ? this.type.buttonClickOn() : this.type.buttonClickOff();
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
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (!((Boolean)state.getValue(POWERED)))
      return; 
    checkPressed(state, level, pos);
  }
  
  protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
    if (level.isClientSide() || !this.type.canButtonBeActivatedByArrows() || (Boolean)state.getValue(POWERED))
      return; 
    checkPressed(state, level, pos);
  }
  
  protected void checkPressed(BlockState state, Level level, BlockPos pos) {
    AbstractArrow firstArrow = this.type.canButtonBeActivatedByArrows() ? level.<AbstractArrow>getEntitiesOfClass(AbstractArrow.class, state.getShape(level, pos).bounds().move(pos)).stream().findFirst().orElse(null) : null;
    boolean shouldBePressed = (firstArrow != null);
    boolean wasPressed = (Boolean)state.getValue(POWERED);
    if (shouldBePressed != wasPressed) {
      level.setBlock(pos, state.setValue(POWERED, Boolean.valueOf(shouldBePressed)), 3);
      updateNeighbours(state, level, pos);
      playSound(null, level, pos, shouldBePressed);
      level.gameEvent(firstArrow, shouldBePressed ? GameEvent.BLOCK_ACTIVATE : GameEvent.BLOCK_DEACTIVATE, pos);
    } 
    if (shouldBePressed)
      level.scheduleTick(new BlockPos(pos), this, this.ticksToStayPressed); 
  }
  
  private void updateNeighbours(BlockState state, Level level, BlockPos pos) {
    Direction front = getConnectedDirection(state).getOpposite();
    Orientation orientation = ExperimentalRedstoneUtils.initialOrientation(level, front, front.getAxis().isHorizontal() ? Direction.UP : (Direction)state.getValue(FACING));
    level.updateNeighborsAt(pos, this, orientation);
    level.updateNeighborsAt(pos.relative(front), this, orientation);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, POWERED, FACE);
  }
}
