package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

public class RedStoneOreBlock extends Block {
  public static final MapCodec<RedStoneOreBlock> CODEC = simpleCodec(RedStoneOreBlock::new);
  
  public MapCodec<RedStoneOreBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty LIT = RedstoneTorchBlock.LIT;
  
  public RedStoneOreBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(defaultBlockState().setValue(LIT, Boolean.valueOf(false)));
  }
  
  protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
    interact(state, level, pos);
    super.attack(state, level, pos, player);
  }
  
  public void stepOn(Level level, BlockPos pos, BlockState onState, Entity entity) {
    if (!entity.isSteppingCarefully())
      interact(onState, level, pos); 
    super.stepOn(level, pos, onState, entity);
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    if (level.isClientSide()) {
      spawnParticles(level, pos);
    } else {
      interact(state, level, pos);
    } 
    if (itemStack.getItem() instanceof net.minecraft.world.item.BlockItem && new BlockPlaceContext(player, hand, itemStack, hitResult).canPlace())
      return InteractionResult.PASS; 
    return InteractionResult.SUCCESS;
  }
  
  private static void interact(BlockState state, Level level, BlockPos pos) {
    spawnParticles(level, pos);
    if (!((Boolean)state.getValue(LIT)))
      level.setBlock(pos, state.setValue(LIT, Boolean.valueOf(true)), 3); 
  }
  
  protected boolean isRandomlyTicking(BlockState state) {
    return (Boolean)state.getValue(LIT);
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if ((Boolean)state.getValue(LIT))
      level.setBlock(pos, state.setValue(LIT, Boolean.valueOf(false)), 3); 
  }
  
  protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
    super.spawnAfterBreak(state, level, pos, tool, dropExperience);
    if (dropExperience)
      tryDropExperience(level, pos, tool, UniformInt.of(1, 5)); 
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if ((Boolean)state.getValue(LIT))
      spawnParticles(level, pos); 
  }
  
  private static void spawnParticles(Level level, BlockPos pos) {
    double offset = 0.5625D;
    RandomSource random = level.getRandom();
    for (Direction direction : Direction.values()) {
      BlockPos relative = pos.relative(direction);
      if (!level.getBlockState(relative).isSolidRender()) {
        Direction.Axis axis = direction.getAxis();
        double dx = (axis == Direction.Axis.X) ? (0.5D + 0.5625D * (double)direction.getStepX()) : (double)random.nextFloat();
        double dy = (axis == Direction.Axis.Y) ? (0.5D + 0.5625D * (double)direction.getStepY()) : (double)random.nextFloat();
        double dz = (axis == Direction.Axis.Z) ? (0.5D + 0.5625D * (double)direction.getStepZ()) : (double)random.nextFloat();
        level.addParticle(DustParticleOptions.REDSTONE, (double)pos.getX() + dx, (double)pos.getY() + dy, (double)pos.getZ() + dz, 0.0D, 0.0D, 0.0D);
      } 
    } 
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(LIT);
  }
}
