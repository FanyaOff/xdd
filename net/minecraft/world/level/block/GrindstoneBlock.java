package net.minecraft.world.level.block;

import com.mojang.math.OctahedralGroup;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GrindstoneBlock extends FaceAttachedHorizontalDirectionalBlock {
  public static final MapCodec<GrindstoneBlock> CODEC = simpleCodec(GrindstoneBlock::new);
  
  public MapCodec<GrindstoneBlock> codec() {
    return CODEC;
  }
  
  private static final Component CONTAINER_TITLE = Component.translatable("container.grindstone_title");
  
  private final Function<BlockState, VoxelShape> shapes;
  
  protected GrindstoneBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FACE, AttachFace.WALL));
    this.shapes = makeShapes();
  }
  
  private Function<BlockState, VoxelShape> makeShapes() {
    VoxelShape leftLegs = Shapes.or(
        Block.box(2.0D, 6.0D, 7.0D, 4.0D, 10.0D, 16.0D), 
        Block.box(2.0D, 5.0D, 3.0D, 4.0D, 11.0D, 9.0D));
    VoxelShape rightLegs = Shapes.rotate(leftLegs, OctahedralGroup.INVERT_X);
    VoxelShape north = Shapes.or(
        Block.boxZ(8.0D, 2.0D, 14.0D, 0.0D, 12.0D), new VoxelShape[] { leftLegs, rightLegs });
    Map<AttachFace, Map<Direction, VoxelShape>> attachFace = Shapes.rotateAttachFace(north);
    return getShapeForEachState(state -> ((Map)attachFace.get(state.getValue(FACE))).get(state.getValue(FACING)));
  }
  
  private VoxelShape getVoxelShape(BlockState state) {
    return this.shapes.apply(state);
  }
  
  protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return getVoxelShape(state);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return getVoxelShape(state);
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    return true;
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if (!level.isClientSide()) {
      player.openMenu(state.getMenuProvider(level, pos));
      player.awardStat(Stats.INTERACT_WITH_GRINDSTONE);
    } 
    return InteractionResult.SUCCESS;
  }
  
  protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
    return new SimpleMenuProvider((containerId, inventory, player) -> new GrindstoneMenu(containerId, inventory, ContainerLevelAccess.create(level, pos)), CONTAINER_TITLE);
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, FACE);
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
}
