package net.minecraft.world.level.block;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.UnmodifiableIterator;
import com.mojang.serialization.MapCodec;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class RespawnAnchorBlock extends Block {
  public static final MapCodec<RespawnAnchorBlock> CODEC = simpleCodec(RespawnAnchorBlock::new);
  
  public static final int MIN_CHARGES = 0;
  
  public static final int MAX_CHARGES = 4;
  
  public MapCodec<RespawnAnchorBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty CHARGE = BlockStateProperties.RESPAWN_ANCHOR_CHARGES;
  
  private static final ImmutableList<Vec3i> RESPAWN_HORIZONTAL_OFFSETS = ImmutableList.of(new Vec3i(0, 0, -1), new Vec3i(-1, 0, 0), new Vec3i(0, 0, 1), new Vec3i(1, 0, 0), new Vec3i(-1, 0, -1), new Vec3i(1, 0, -1), new Vec3i(-1, 0, 1), new Vec3i(1, 0, 1));
  
  private static final ImmutableList<Vec3i> RESPAWN_OFFSETS = new ImmutableList.Builder()
    .addAll((Iterable)RESPAWN_HORIZONTAL_OFFSETS)
    .addAll(RESPAWN_HORIZONTAL_OFFSETS.stream().map(Vec3i::below).iterator())
    .addAll(RESPAWN_HORIZONTAL_OFFSETS.stream().map(Vec3i::above).iterator())
    .add(new Vec3i(0, 1, 0))
    .build();
  
  public RespawnAnchorBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(CHARGE, Integer.valueOf(0)));
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    if (isRespawnFuel(itemStack) && 
      canBeCharged(state)) {
      charge(player, level, pos, state);
      itemStack.consume(1, player);
      return InteractionResult.SUCCESS;
    } 
    if (hand == InteractionHand.MAIN_HAND && isRespawnFuel(player.getItemInHand(InteractionHand.OFF_HAND)) && canBeCharged(state))
      return InteractionResult.PASS; 
    return InteractionResult.TRY_WITH_EMPTY_HAND;
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    ServerLevel serverLevel;
    if ((Integer)state.getValue(CHARGE) == 0)
      return InteractionResult.PASS; 
    if (level instanceof ServerLevel) {
      serverLevel = (ServerLevel)level;
    } else {
      return InteractionResult.CONSUME;
    } 
    if (canSetSpawn(serverLevel, pos)) {
      if (player instanceof ServerPlayer) {
        ServerPlayer serverPlayer = (ServerPlayer)player;
        ServerPlayer.RespawnConfig respawnConfig = serverPlayer.getRespawnConfig();
        ServerPlayer.RespawnConfig newRespawnConfig = new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(serverLevel.dimension(), pos, 0.0F, 0.0F), false);
        if (respawnConfig == null || !respawnConfig.isSamePosition(newRespawnConfig)) {
          serverPlayer.setRespawnPosition(newRespawnConfig, true);
          serverLevel.playSound(null, (double)pos.getX() + 0.5D, (double)pos.getY() + 0.5D, (double)pos.getZ() + 0.5D, SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.BLOCKS, 1.0F, 1.0F);
          return InteractionResult.SUCCESS_SERVER;
        } 
      } 
      return InteractionResult.CONSUME;
    } 
    explode(state, serverLevel, pos);
    return InteractionResult.SUCCESS_SERVER;
  }
  
  private static boolean isRespawnFuel(ItemStack itemInHand) {
    return itemInHand.is(Items.GLOWSTONE);
  }
  
  private static boolean canBeCharged(BlockState state) {
    return ((Integer)state.getValue(CHARGE) < 4);
  }
  
  private static boolean isWaterThatWouldFlow(BlockPos pos, Level level) {
    FluidState fluid = level.getFluidState(pos);
    if (!fluid.is(FluidTags.WATER))
      return false; 
    if (fluid.isSource())
      return true; 
    float amount = (float)fluid.getAmount();
    if (amount < 2.0F)
      return false; 
    FluidState fluidBelow = level.getFluidState(pos.below());
    return !fluidBelow.is(FluidTags.WATER);
  }
  
  private void explode(BlockState state, ServerLevel level, final BlockPos pos) {
    level.removeBlock(pos, false);
    Objects.requireNonNull(pos);
    boolean anyWaterNeighbors = Direction.Plane.HORIZONTAL.stream().map(pos::relative)
      .anyMatch(neighborPos -> isWaterThatWouldFlow(neighborPos, level));
    final boolean inWater = (anyWaterNeighbors || level.getFluidState(pos.above()).is(FluidTags.WATER));
    ExplosionDamageCalculator damageCalculator = new ExplosionDamageCalculator(this) {
        public Optional<Float> getBlockExplosionResistance(Explosion explosion, BlockGetter level, BlockPos testPos, BlockState block, FluidState fluid) {
          if (testPos.equals(pos) && inWater)
            return Optional.of(Float.valueOf(Blocks.WATER.getExplosionResistance())); 
          return super.getBlockExplosionResistance(explosion, level, testPos, block, fluid);
        }
      };
    Vec3 boomPos = Vec3.atCenterOf(pos);
    level.explode(null, level.damageSources().badRespawnPointExplosion(boomPos), damageCalculator, boomPos, 5.0F, true, Level.ExplosionInteraction.BLOCK);
  }
  
  public static boolean canSetSpawn(ServerLevel level, BlockPos pos) {
    return level.environmentAttributes().getValue(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, pos);
  }
  
  public static void charge(Entity sourceEntity, Level level, BlockPos pos, BlockState state) {
    BlockState newState = state.setValue(CHARGE, Integer.valueOf((Integer)state.getValue(CHARGE) + 1));
    level.setBlock(pos, newState, 3);
    level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(sourceEntity, newState));
    level.playSound(null, (double)pos.getX() + 0.5D, (double)pos.getY() + 0.5D, (double)pos.getZ() + 0.5D, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.0F, 1.0F);
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if ((Integer)state.getValue(CHARGE) == 0)
      return; 
    if (random.nextInt(100) == 0)
      level.playLocalSound(pos, SoundEvents.RESPAWN_ANCHOR_AMBIENT, SoundSource.BLOCKS, 1.0F, 1.0F, false); 
    double x = (double)pos.getX() + 0.5D + 0.5D - random.nextDouble();
    double y = (double)pos.getY() + 1.0D;
    double z = (double)pos.getZ() + 0.5D + 0.5D - random.nextDouble();
    double ya = (double)random.nextFloat() * 0.04D;
    level.addParticle(ParticleTypes.REVERSE_PORTAL, x, y, z, 0.0D, ya, 0.0D);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(CHARGE);
  }
  
  protected boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }
  
  public static int getScaledChargeLevel(BlockState state, int maximum) {
    return Mth.floor((float)((Integer)state.getValue(CHARGE) - 0) / 4.0F * (float)maximum);
  }
  
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    return getScaledChargeLevel(state, 15);
  }
  
  public static Optional<Vec3> findStandUpPosition(EntityType<?> type, CollisionGetter level, BlockPos pos) {
    Optional<Vec3> safePosition = findStandUpPosition(type, level, pos, true);
    if (safePosition.isPresent())
      return safePosition; 
    return findStandUpPosition(type, level, pos, false);
  }
  
  private static Optional<Vec3> findStandUpPosition(EntityType<?> type, CollisionGetter level, BlockPos pos, boolean checkDangerous) {
    BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
    for (UnmodifiableIterator<Vec3i> unmodifiableIterator = RESPAWN_OFFSETS.iterator(); unmodifiableIterator.hasNext(); ) {
      Vec3i offset = unmodifiableIterator.next();
      blockPos.set(pos).move(offset);
      Vec3 position = DismountHelper.findSafeDismountLocation(type, level, blockPos, checkDangerous);
      if (position != null)
        return Optional.of(position); 
    } 
    return Optional.empty();
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
}
