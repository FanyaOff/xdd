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

public class CaveVinesBlock extends GrowingPlantHeadBlock implements CaveVines {
  public static final MapCodec<CaveVinesBlock> CODEC = simpleCodec(CaveVinesBlock::new);
  
  private static final float CHANCE_OF_BERRIES_ON_GROWTH = 0.11F;
  
  public MapCodec<CaveVinesBlock> codec() {
    return CODEC;
  }
  
  public CaveVinesBlock(BlockBehaviour.Properties properties) {
    super(properties, Direction.DOWN, SHAPE, false, 0.1D);
    registerDefaultState(this.stateDefinition.any().setValue(AGE, Integer.valueOf(0)).setValue(BERRIES, Boolean.valueOf(false)));
  }
  
  protected int getBlocksToGrowWhenBonemealed(RandomSource random) {
    return 1;
  }
  
  protected boolean canGrowInto(BlockState state) {
    return state.isAir();
  }
  
  protected Block getBodyBlock() {
    return Blocks.CAVE_VINES_PLANT;
  }
  
  protected BlockState updateBodyAfterConvertedFromHead(BlockState headState, BlockState bodyState) {
    return bodyState.setValue(BERRIES, headState.getValue(BERRIES));
  }
  
  protected BlockState getGrowIntoState(BlockState growFromState, RandomSource random) {
    return super.getGrowIntoState(growFromState, random).setValue(BERRIES, Boolean.valueOf((random.nextFloat() < 0.11F)));
  }
  
  protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
    return new ItemStack(Items.GLOW_BERRIES);
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    return CaveVines.use(player, state, level, pos);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    super.createBlockStateDefinition(builder);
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
