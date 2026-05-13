package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SweetBerryBushBlock extends VegetationBlock implements BonemealableBlock {
  public static final MapCodec<SweetBerryBushBlock> CODEC = simpleCodec(SweetBerryBushBlock::new);
  
  private static final float HURT_SPEED_THRESHOLD = 0.003F;
  
  public static final int MAX_AGE = 3;
  
  public MapCodec<SweetBerryBushBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
  
  private static final VoxelShape SHAPE_SAPLING = Block.column(10.0D, 0.0D, 8.0D);
  
  private static final VoxelShape SHAPE_GROWING = Block.column(14.0D, 0.0D, 16.0D);
  
  public SweetBerryBushBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(AGE, Integer.valueOf(0)));
  }
  
  protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
    return new ItemStack(Items.SWEET_BERRIES);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    switch ((Integer)state.getValue(AGE)) {
      case 0:
      
      case 3:
      
      default:
        break;
    } 
    return 

      
      SHAPE_GROWING;
  }
  
  protected boolean isRandomlyTicking(BlockState state) {
    return ((Integer)state.getValue(AGE) < 3);
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    int age = (Integer)state.getValue(AGE);
    if (age < 3 && random.nextInt(5) == 0 && level.getRawBrightness(pos.above(), 0) >= 9) {
      BlockState newState = state.setValue(AGE, Integer.valueOf(age + 1));
      level.setBlock(pos, newState, 2);
      level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(newState));
    } 
  }
  
  protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
    if (!(entity instanceof net.minecraft.world.entity.LivingEntity) || entity.is(EntityTypes.FOX) || entity.is(EntityTypes.BEE))
      return; 
    entity.makeStuckInBlock(state, new Vec3(0.800000011920929D, 0.75D, 0.800000011920929D));
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if ((Integer)state.getValue(AGE) != 0) {
        Vec3 movement = entity.isClientAuthoritative() ? 
          entity.getKnownMovement() : 
          entity.oldPosition().subtract(entity.position());
        if (movement.horizontalDistanceSqr() > 0.0D) {
          double xs = Math.abs(movement.x());
          double zs = Math.abs(movement.z());
          if (xs >= 0.003000000026077032D || zs >= 0.003000000026077032D)
            entity.hurtServer(serverLevel, level.damageSources().sweetBerryBush(), 1.0F); 
        } 
        return;
      } 
    } 
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    int age = (Integer)state.getValue(AGE);
    boolean isMaxAge = (age == 3);
    if (!isMaxAge && itemStack.is(Items.BONE_MEAL))
      return InteractionResult.PASS; 
    return super.useItemOn(itemStack, state, level, pos, player, hand, hitResult);
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if ((Integer)state.getValue(AGE) > 1) {
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        Block.dropFromBlockInteractLootTable(serverLevel, BuiltInLootTables.HARVEST_SWEET_BERRY_BUSH, state, 


            
            level.getBlockEntity(pos), null, player, (serverlvl, itemStack) -> 

            
            Block.popResource(serverlvl, pos, itemStack));
        serverLevel.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + serverLevel.getRandom().nextFloat() * 0.4F);
        BlockState newState = state.setValue(AGE, Integer.valueOf(1));
        serverLevel.setBlock(pos, newState, 2);
        serverLevel.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, newState));
      } 
      return InteractionResult.SUCCESS;
    } 
    return super.useWithoutItem(state, level, pos, player, hitResult);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(AGE);
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    return ((Integer)state.getValue(AGE) < 3);
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return true;
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    int newAge = Math.min(3, (Integer)state.getValue(AGE) + 1);
    level.setBlock(pos, state.setValue(AGE, Integer.valueOf(newAge)), 2);
  }
}
