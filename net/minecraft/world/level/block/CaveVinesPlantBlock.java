package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

public class CaveVinesPlantBlock extends GrowingPlantBodyBlock implements CaveVines {
  public static final MapCodec<CaveVinesPlantBlock> CODEC = simpleCodec(CaveVinesPlantBlock::new);
  
  public MapCodec<CaveVinesPlantBlock> codec() {
    return CODEC;
  }
  
  public CaveVinesPlantBlock(BlockBehaviour.Properties properties) {
    super(properties, Direction.DOWN, SHAPE, false);
    registerDefaultState(this.stateDefinition.any().setValue(BERRIES, Boolean.valueOf(false)));
  }
  
  protected GrowingPlantHeadBlock getHeadBlock() {
    return (GrowingPlantHeadBlock)Blocks.CAVE_VINES;
  }
  
  protected BlockState updateHeadAfterConvertedFromBody(BlockState bodyState, BlockState headState) {
    return headState.setValue(BERRIES, bodyState.getValue(BERRIES));
  }
  
  protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
    return new ItemStack(Items.GLOW_BERRIES);
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    return CaveVines.use(player, state, level, pos);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(BERRIES);
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    return !((Boolean)state.getValue(BERRIES));
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return true;
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    level.setBlock(pos, state.setValue(BERRIES, Boolean.valueOf(true)), 2);
  }
}
