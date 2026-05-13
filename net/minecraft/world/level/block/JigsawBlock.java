package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.FrontAndTop;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JigsawBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.BlockHitResult;

public class JigsawBlock extends Block implements EntityBlock, GameMasterBlock {
  public static final MapCodec<JigsawBlock> CODEC = simpleCodec(JigsawBlock::new);
  
  public MapCodec<JigsawBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<FrontAndTop> ORIENTATION = BlockStateProperties.ORIENTATION;
  
  protected JigsawBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(ORIENTATION, FrontAndTop.NORTH_UP));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(ORIENTATION);
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(ORIENTATION, rotation.rotation().rotate((FrontAndTop)state.getValue(ORIENTATION)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.setValue(ORIENTATION, mirror.rotation().rotate((FrontAndTop)state.getValue(ORIENTATION)));
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    Direction top;
    Direction front = context.getClickedFace();
    if (front.getAxis() == Direction.Axis.Y) {
      top = context.getHorizontalDirection().getOpposite();
    } else {
      top = Direction.UP;
    } 
    return defaultBlockState().setValue(ORIENTATION, FrontAndTop.fromFrontAndTop(front, top));
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new JigsawBlockEntity(worldPosition, blockState);
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof JigsawBlockEntity) {
      JigsawBlockEntity jigsawBlockEntity = (JigsawBlockEntity)blockEntity;
      if (player.canUseGameMasterBlocks()) {
        player.openJigsawBlock(jigsawBlockEntity);
        return InteractionResult.SUCCESS;
      } 
    } 
    return InteractionResult.PASS;
  }
  
  public static boolean canAttach(StructureTemplate.JigsawBlockInfo source, StructureTemplate.JigsawBlockInfo target) {
    Direction sourceFront = getFrontFacing(source.info().state());
    Direction targetFront = getFrontFacing(target.info().state());
    Direction sourceTop = getTopFacing(source.info().state());
    Direction targetTop = getTopFacing(target.info().state());
    JigsawBlockEntity.JointType jointType = source.jointType();
    boolean rollable = (jointType == JigsawBlockEntity.JointType.ROLLABLE);
    return (sourceFront == targetFront.getOpposite() && (rollable || sourceTop == targetTop) && 
      
      source.target().equals(target.name()));
  }
  
  public static Direction getFrontFacing(BlockState state) {
    return ((FrontAndTop)state.getValue(ORIENTATION)).front();
  }
  
  public static Direction getTopFacing(BlockState state) {
    return ((FrontAndTop)state.getValue(ORIENTATION)).top();
  }
}
