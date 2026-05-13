package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CampfireBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
  public static final MapCodec<CampfireBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        Codec.BOOL.fieldOf("spawn_particles").forGetter(b -> b.spawnParticles), 
        (App)Codec.intRange(0, 1000).fieldOf("fire_damage").forGetter(b -> b.fireDamage), 
        (App)propertiesCodec())
      .apply((Applicative)i, CampfireBlock::new));
  
  public MapCodec<CampfireBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty LIT = BlockStateProperties.LIT;
  
  public static final BooleanProperty SIGNAL_FIRE = BlockStateProperties.SIGNAL_FIRE;
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
  
  private static final VoxelShape SHAPE = Block.column(16.0D, 0.0D, 7.0D);
  
  private static final VoxelShape SHAPE_VIRTUAL_POST = Block.column(4.0D, 0.0D, 16.0D);
  
  private static final int SMOKE_DISTANCE = 5;
  
  private final boolean spawnParticles;
  
  private final int fireDamage;
  
  public CampfireBlock(boolean spawnParticles, int fireDamage, BlockBehaviour.Properties properties) {
    super(properties);
    this.spawnParticles = spawnParticles;
    this.fireDamage = fireDamage;
    registerDefaultState(this.stateDefinition.any().setValue(LIT, Boolean.valueOf(true)).setValue(SIGNAL_FIRE, Boolean.valueOf(false)).setValue(WATERLOGGED, Boolean.valueOf(false)).setValue(FACING, Direction.NORTH));
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof CampfireBlockEntity) {
      CampfireBlockEntity campfire = (CampfireBlockEntity)blockEntity;
      ItemStack itemInHand = player.getItemInHand(hand);
      if (level.recipeAccess().propertySet(RecipePropertySet.CAMPFIRE_INPUT).test(itemInHand)) {
        if (level instanceof ServerLevel) {
          ServerLevel serverLevel = (ServerLevel)level;
          if (campfire.placeFood(serverLevel, player, itemInHand)) {
            player.awardStat(Stats.INTERACT_WITH_CAMPFIRE);
            return InteractionResult.SUCCESS_SERVER;
          } 
        } 
        return InteractionResult.CONSUME;
      } 
    } 
    return InteractionResult.TRY_WITH_EMPTY_HAND;
  }
  
  protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
    if ((Boolean)state.getValue(LIT) && entity instanceof net.minecraft.world.entity.LivingEntity)
      entity.hurt(level.damageSources().campfire(), (float)this.fireDamage); 
    super.entityInside(state, level, pos, entity, effectApplier, isPrecise);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    LevelAccessor level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    boolean replacedWater = level.getFluidState(pos).is(Fluids.WATER);
    return defaultBlockState()
      .setValue(WATERLOGGED, Boolean.valueOf(replacedWater))
      .setValue(SIGNAL_FIRE, Boolean.valueOf(isSmokeSource(level.getBlockState(pos.below()))))
      .setValue(LIT, Boolean.valueOf(!replacedWater))
      .setValue(FACING, context.getHorizontalDirection());
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    if (directionToNeighbour == Direction.DOWN)
      return state.setValue(SIGNAL_FIRE, Boolean.valueOf(isSmokeSource(neighbourState))); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  private boolean isSmokeSource(BlockState blockState) {
    return blockState.is(Blocks.HAY_BLOCK);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if (!((Boolean)state.getValue(LIT)))
      return; 
    if (random.nextInt(10) == 0)
      level.playLocalSound((double)pos.getX() + 0.5D, (double)pos.getY() + 0.5D, (double)pos.getZ() + 0.5D, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.5F + random.nextFloat(), random.nextFloat() * 0.7F + 0.6F, false); 
    if (this.spawnParticles && random.nextInt(5) == 0)
      for (int i = 0; i < random.nextInt(1) + 1; i++)
        level.addParticle(ParticleTypes.LAVA, (double)pos.getX() + 0.5D, (double)pos.getY() + 0.5D, (double)pos.getZ() + 0.5D, (double)(random.nextFloat() / 2.0F), 5.0E-5D, (double)(random.nextFloat() / 2.0F));  
  }
  
  public static void dowse(Entity source, LevelAccessor level, BlockPos pos, BlockState state) {
    if (level.isClientSide())
      for (int j = 0; j < 20; j++)
        makeParticles((Level)level, pos, ((Boolean)state.getValue(SIGNAL_FIRE)).booleanValue(), true);  
    level.gameEvent(source, GameEvent.BLOCK_CHANGE, pos);
  }
  
  public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
    if (!((Boolean)state.getValue(BlockStateProperties.WATERLOGGED)) && fluidState.is(Fluids.WATER)) {
      boolean isLit = (Boolean)state.getValue(LIT);
      if (isLit) {
        if (!level.isClientSide())
          level.playSound(null, pos, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 1.0F, 1.0F); 
        dowse(null, level, pos, state);
      } 
      level.setBlock(pos, state.setValue(WATERLOGGED, Boolean.valueOf(true)).setValue(LIT, Boolean.valueOf(false)), 3);
      level.scheduleTick(pos, fluidState.getType(), fluidState.getType().getTickDelay(level));
      return true;
    } 
    return false;
  }
  
  protected void onProjectileHit(Level level, BlockState state, BlockHitResult blockHit, Projectile projectile) {
    BlockPos pos = blockHit.getBlockPos();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (projectile.isOnFire() && projectile.mayInteract(serverLevel, pos) && !((Boolean)state.getValue(LIT)) && !((Boolean)state.getValue(WATERLOGGED)))
        level.setBlock(pos, state.setValue(BlockStateProperties.LIT, Boolean.valueOf(true)), 11); 
    } 
  }
  
  public static void makeParticles(Level level, BlockPos pos, boolean isSignalFire, boolean smoking) {
    RandomSource random = level.getRandom();
    SimpleParticleType smokeParticle = isSignalFire ? ParticleTypes.CAMPFIRE_SIGNAL_SMOKE : ParticleTypes.CAMPFIRE_COSY_SMOKE;
    level.addAlwaysVisibleParticle(smokeParticle, true, 
        
        (double)pos.getX() + 0.5D + random.nextDouble() / 3.0D * (double)(random.nextBoolean() ? true : -1), 
        (double)pos.getY() + random.nextDouble() + random.nextDouble(), 
        (double)pos.getZ() + 0.5D + random.nextDouble() / 3.0D * (double)(random.nextBoolean() ? true : -1), 0.0D, 0.07D, 0.0D);
    if (smoking)
      level.addParticle(ParticleTypes.SMOKE, 
          (double)pos.getX() + 0.5D + random.nextDouble() / 4.0D * (double)(random.nextBoolean() ? true : -1), 
          (double)pos.getY() + 0.4D, 
          (double)pos.getZ() + 0.5D + random.nextDouble() / 4.0D * (double)(random.nextBoolean() ? true : -1), 0.0D, 0.005D, 0.0D); 
  }
  
  public static boolean isSmokeyPos(Level level, BlockPos pos) {
    for (int i = 1; i <= 5; i++) {
      BlockPos posToCheck = pos.below(i);
      BlockState blockState = level.getBlockState(posToCheck);
      if (isLitCampfire(blockState))
        return true; 
      boolean smokeBlocked = Shapes.joinIsNotEmpty(SHAPE_VIRTUAL_POST, blockState.getCollisionShape(level, pos, CollisionContext.empty()), BooleanOp.AND);
      if (smokeBlocked) {
        BlockState belowState = level.getBlockState(posToCheck.below());
        return isLitCampfire(belowState);
      } 
    } 
    return false;
  }
  
  public static boolean isLitCampfire(BlockState blockState) {
    return (blockState.hasProperty(LIT) && blockState.is(BlockTags.CAMPFIRES) && (Boolean)blockState.getValue(LIT));
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(LIT, SIGNAL_FIRE, WATERLOGGED, FACING);
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new CampfireBlockEntity(worldPosition, blockState);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if ((Boolean)blockState.getValue(LIT)) {
        RecipeManager.CachedCheck<SingleRecipeInput, CampfireCookingRecipe> quickCheck = RecipeManager.createCheck(RecipeType.CAMPFIRE_COOKING);
        return createTickerHelper(type, BlockEntityTypes.CAMPFIRE, (innerLevel, pos, state, entity) -> CampfireBlockEntity.cookTick(serverLevel, pos, state, entity, quickCheck));
      } 
      return createTickerHelper(type, BlockEntityTypes.CAMPFIRE, CampfireBlockEntity::cooldownTick);
    } 
    if ((Boolean)blockState.getValue(LIT))
      return createTickerHelper(type, BlockEntityTypes.CAMPFIRE, CampfireBlockEntity::particleTick); 
    return null;
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
  
  public static boolean canLight(BlockState state) {
    return (state.is(BlockTags.CAMPFIRES, s -> (s.hasProperty(WATERLOGGED) && s.hasProperty(LIT))) && !((Boolean)state.getValue(WATERLOGGED)) && !((Boolean)state.getValue(LIT)));
  }
}
