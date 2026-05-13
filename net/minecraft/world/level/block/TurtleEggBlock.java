package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.turtle.Turtle;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TurtleEggBlock extends Block {
  public static final MapCodec<TurtleEggBlock> CODEC = simpleCodec(TurtleEggBlock::new);
  
  public MapCodec<TurtleEggBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty HATCH = BlockStateProperties.HATCH;
  
  public static final IntegerProperty EGGS = BlockStateProperties.EGGS;
  
  public static final int MAX_HATCH_LEVEL = 2;
  
  public static final int MIN_EGGS = 1;
  
  public static final int MAX_EGGS = 4;
  
  private static final VoxelShape SHAPE_SINGLE = Block.box(3.0D, 0.0D, 3.0D, 12.0D, 7.0D, 12.0D);
  
  private static final VoxelShape SHAPE_MULTIPLE = Block.column(14.0D, 0.0D, 7.0D);
  
  public TurtleEggBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(HATCH, Integer.valueOf(0)).setValue(EGGS, Integer.valueOf(1)));
  }
  
  public void stepOn(Level level, BlockPos pos, BlockState onState, Entity entity) {
    if (!entity.isSteppingCarefully())
      destroyEgg(level, onState, pos, entity, 100); 
    super.stepOn(level, pos, onState, entity);
  }
  
  public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
    if (!(entity instanceof net.minecraft.world.entity.monster.zombie.Zombie))
      destroyEgg(level, state, pos, entity, 3); 
    super.fallOn(level, state, pos, entity, fallDistance);
  }
  
  private void destroyEgg(Level level, BlockState state, BlockPos pos, Entity entity, int randomness) {
    if (state.is(Blocks.TURTLE_EGG) && level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (canDestroyEgg(serverLevel, entity) && 
        level.getRandom().nextInt(randomness) == 0)
        decreaseEggs(serverLevel, pos, state); 
    } 
  }
  
  private void decreaseEggs(Level level, BlockPos pos, BlockState state) {
    level.playSound(null, pos, SoundEvents.TURTLE_EGG_BREAK, SoundSource.BLOCKS, 0.7F, 0.9F + level.getRandom().nextFloat() * 0.2F);
    int numberOfEggs = (Integer)state.getValue(EGGS);
    if (numberOfEggs <= 1) {
      level.destroyBlock(pos, false);
    } else {
      level.setBlock(pos, state.setValue(EGGS, Integer.valueOf(numberOfEggs - 1)), 2);
      level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(state));
      level.levelEvent(2001, pos, Block.getId(state));
    } 
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (shouldUpdateHatchLevel(level, pos) && onSand(level, pos)) {
      int hatch = (Integer)state.getValue(HATCH);
      if (hatch < 2) {
        level.playSound(null, pos, SoundEvents.TURTLE_EGG_CRACK, SoundSource.BLOCKS, 0.7F, 0.9F + random.nextFloat() * 0.2F);
        level.setBlock(pos, state.setValue(HATCH, Integer.valueOf(hatch + 1)), 2);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(state));
      } else {
        level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 0.7F, 0.9F + random.nextFloat() * 0.2F);
        level.removeBlock(pos, false);
        level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(state));
        for (int i = 0; i < (Integer)state.getValue(EGGS); i++) {
          level.levelEvent(2001, pos, Block.getId(state));
          Turtle turtle = EntityTypes.TURTLE.create(level, EntitySpawnReason.BREEDING);
          if (turtle != null) {
            turtle.setAge(-24000);
            turtle.setHomePos(pos);
            turtle.snapTo((double)pos.getX() + 0.3D + (double)i * 0.2D, (double)pos.getY(), (double)pos.getZ() + 0.3D, 0.0F, 0.0F);
            level.addFreshEntity(turtle);
          } 
        } 
      } 
    } 
  }
  
  public static boolean onSand(BlockGetter level, BlockPos pos) {
    return isSand(level, pos.below());
  }
  
  public static boolean isSand(BlockGetter level, BlockPos pos) {
    return level.getBlockState(pos).is(BlockTags.SAND);
  }
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    if (onSand(level, pos) && !level.isClientSide())
      level.levelEvent(2012, pos, 15); 
  }
  
  private boolean shouldUpdateHatchLevel(Level level, BlockPos pos) {
    float chance = level.environmentAttributes().getValue(EnvironmentAttributes.TURTLE_EGG_HATCH_CHANCE, pos);
    return (chance > 0.0F && level.getRandom().nextFloat() < chance);
  }
  
  public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity, ItemStack destroyedWith) {
    super.playerDestroy(level, player, pos, state, blockEntity, destroyedWith);
    decreaseEggs(level, pos, state);
  }
  
  protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
    if (!context.isSecondaryUseActive() && context.getItemInHand().is(asItem()) && (Integer)state.getValue(EGGS) < 4)
      return true; 
    return super.canBeReplaced(state, context);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState state = context.getLevel().getBlockState(context.getClickedPos());
    if (state.is(this))
      return state.setValue(EGGS, Integer.valueOf(Math.min(4, (Integer)state.getValue(EGGS) + 1))); 
    return super.getStateForPlacement(context);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return ((Integer)state.getValue(EGGS) == 1) ? SHAPE_SINGLE : SHAPE_MULTIPLE;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(HATCH, EGGS);
  }
  
  private boolean canDestroyEgg(ServerLevel level, Entity entity) {
    if (entity instanceof Turtle || entity instanceof net.minecraft.world.entity.ambient.Bat)
      return false; 
    if (entity instanceof net.minecraft.world.entity.LivingEntity)
      return (entity instanceof Player || level.getGameRules().get(GameRules.MOB_GRIEFING)); 
    return false;
  }
}
