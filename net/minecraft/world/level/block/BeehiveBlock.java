package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BeehiveBlock extends BaseEntityBlock {
  public static final MapCodec<BeehiveBlock> CODEC = simpleCodec(BeehiveBlock::new);
  
  public MapCodec<BeehiveBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
  
  public static final IntegerProperty HONEY_LEVEL = BlockStateProperties.LEVEL_HONEY;
  
  public static final int MAX_HONEY_LEVELS = 5;
  
  public BeehiveBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(HONEY_LEVEL, Integer.valueOf(0)).setValue(FACING, Direction.NORTH));
  }
  
  protected boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }
  
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    return (Integer)state.getValue(HONEY_LEVEL);
  }
  
  public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity, ItemStack destroyedWith) {
    super.playerDestroy(level, player, pos, state, blockEntity, destroyedWith);
    if (!level.isClientSide() && 
      blockEntity instanceof BeehiveBlockEntity) {
      BeehiveBlockEntity beehiveBlockEntity = (BeehiveBlockEntity)blockEntity;
      if (!EnchantmentHelper.hasTag(destroyedWith, EnchantmentTags.PREVENTS_BEE_SPAWNS_WHEN_MINING)) {
        beehiveBlockEntity.emptyAllLivingFromHive(player, state, BeehiveBlockEntity.BeeReleaseStatus.EMERGENCY);
        Containers.updateNeighboursAfterDestroy(state, level, pos);
        angerNearbyBees(level, pos);
      } 
      CriteriaTriggers.BEE_NEST_DESTROYED.trigger((ServerPlayer)player, state, destroyedWith, beehiveBlockEntity.getOccupantCount());
    } 
  }
  
  protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> onHit) {
    super.onExplosionHit(state, level, pos, explosion, onHit);
    angerNearbyBees(level, pos);
  }
  
  private void angerNearbyBees(Level level, BlockPos pos) {
    AABB areaAroundBeehive = new AABB(pos).inflate(8.0D, 6.0D, 8.0D);
    List<Bee> beesToAnger = level.getEntitiesOfClass(Bee.class, areaAroundBeehive);
    if (!beesToAnger.isEmpty()) {
      List<Player> playersToBeAngryAt = level.getEntitiesOfClass(Player.class, areaAroundBeehive);
      if (playersToBeAngryAt.isEmpty())
        return; 
      for (Bee bee : beesToAnger) {
        if (bee.getTarget() == null) {
          Player angerTarget = Util.<Player>getRandom(playersToBeAngryAt, level.getRandom());
          bee.setTarget(angerTarget);
        } 
      } 
    } 
  }
  
  public static void dropHoneycomb(ServerLevel level, ItemStack tool, BlockState blockState, BlockEntity blockEntity, Entity entity, BlockPos pos) {
    dropFromBlockInteractLootTable(level, BuiltInLootTables.HARVEST_BEEHIVE, blockState, blockEntity, tool, entity, (serverLevel, stack) -> popResource(serverLevel, pos, stack));
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    assert false : "Decompilation failed at line #140 -> offsets [0]";
    assert false : "Decompilation failed at line #141 -> offsets [15]";
    assert false : "Decompilation failed at line #143 -> offsets [18]";
    assert false : "Decompilation failed at line #144 -> offsets [24]";
    assert false : "Decompilation failed at line #145 -> offsets [30]";
    assert false : "Decompilation failed at line #146 -> offsets [53]";
    assert false : "Decompilation failed at line #147 -> offsets [70]";
    assert false : "Decompilation failed at line #148 -> offsets [98]";
    assert false : "Decompilation failed at line #149 -> offsets [110]";
    assert false : "Decompilation failed at line #150 -> offsets [113]";
    assert false : "Decompilation failed at line #151 -> offsets [127]";
    assert false : "Decompilation failed at line #152 -> offsets [137]";
    assert false : "Decompilation failed at line #153 -> offsets [142]";
    assert false : "Decompilation failed at line #154 -> offsets [171]";
    assert false : "Decompilation failed at line #155 -> offsets [178]";
    assert false : "Decompilation failed at line #156 -> offsets [198]";
    assert false : "Decompilation failed at line #157 -> offsets [219]";
    assert false : "Decompilation failed at line #159 -> offsets [236]";
    assert false : "Decompilation failed at line #160 -> offsets [239]";
    assert false : "Decompilation failed at line #162 -> offsets [250]";
    assert false : "Decompilation failed at line #163 -> offsets [262]";
    assert false : "Decompilation failed at line #167 -> offsets [275]";
    assert false : "Decompilation failed at line #168 -> offsets [280]";
    assert false : "Decompilation failed at line #170 -> offsets [289]";
    assert false : "Decompilation failed at line #171 -> offsets [299]";
    assert false : "Decompilation failed at line #173 -> offsets [306]";
    assert false : "Decompilation failed at line #175 -> offsets [322]";
    assert false : "Decompilation failed at line #177 -> offsets [330]";
    assert false : "Decompilation failed at line #180 -> offsets [334]";
  }
  
  private boolean hiveContainsBees(Level level, BlockPos pos) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof BeehiveBlockEntity) {
      BeehiveBlockEntity beehiveBlockEntity = (BeehiveBlockEntity)blockEntity;
      return !beehiveBlockEntity.isEmpty();
    } 
    return false;
  }
  
  public void releaseBeesAndResetHoneyLevel(Level level, BlockState state, BlockPos pos, Player player, BeehiveBlockEntity.BeeReleaseStatus beeReleaseStatus) {
    resetHoneyLevel(level, state, pos);
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof BeehiveBlockEntity) {
      BeehiveBlockEntity beehiveBlockEntity = (BeehiveBlockEntity)blockEntity;
      beehiveBlockEntity.emptyAllLivingFromHive(player, state, beeReleaseStatus);
    } 
  }
  
  public void resetHoneyLevel(Level level, BlockState state, BlockPos pos) {
    level.setBlock(pos, state.setValue(HONEY_LEVEL, Integer.valueOf(0)), 3);
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if ((Integer)state.getValue(HONEY_LEVEL) >= 5)
      for (int i = 0; i < random.nextInt(1) + 1; i++)
        trySpawnDripParticles(level, pos, state);  
  }
  
  private void trySpawnDripParticles(Level level, BlockPos pos, BlockState state) {
    if (!state.getFluidState().isEmpty() || level.getRandom().nextFloat() < 0.3F)
      return; 
    VoxelShape collisionShape = state.getCollisionShape(level, pos);
    double topSideHeight = collisionShape.max(Direction.Axis.Y);
    if (topSideHeight >= 1.0D && !state.is(BlockTags.IMPERMEABLE)) {
      double bottomSideHeight = collisionShape.min(Direction.Axis.Y);
      if (bottomSideHeight > 0.0D) {
        spawnParticle(level, pos, collisionShape, (double)pos.getY() + bottomSideHeight - 0.05D);
      } else {
        BlockPos below = pos.below();
        BlockState belowState = level.getBlockState(below);
        VoxelShape belowShape = belowState.getCollisionShape(level, below);
        double belowTopSideHeight = belowShape.max(Direction.Axis.Y);
        if ((belowTopSideHeight < 1.0D || !belowState.isCollisionShapeFullBlock(level, below)) && belowState.getFluidState().isEmpty())
          spawnParticle(level, pos, collisionShape, (double)pos.getY() - 0.05D); 
      } 
    } 
  }
  
  private void spawnParticle(Level level, BlockPos pos, VoxelShape dripShape, double height) {
    spawnFluidParticle(level, (double)pos.getX() + dripShape.min(Direction.Axis.X), 
        (double)pos.getX() + dripShape.max(Direction.Axis.X), 
        (double)pos.getZ() + dripShape.min(Direction.Axis.Z), 
        (double)pos.getZ() + dripShape.max(Direction.Axis.Z), height);
  }
  
  private void spawnFluidParticle(Level level, double x1, double x2, double z1, double z2, double y) {
    level.addParticle(ParticleTypes.DRIPPING_HONEY, Mth.lerp(level.getRandom().nextDouble(), x1, x2), y, Mth.lerp(level.getRandom().nextDouble(), z1, z2), 0.0D, 0.0D, 0.0D);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(HONEY_LEVEL, FACING);
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new BeehiveBlockEntity(worldPosition, blockState);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    return level.isClientSide() ? null : BeehiveBlock.<BeehiveBlockEntity, T>createTickerHelper(type, BlockEntityTypes.BEEHIVE, BeehiveBlockEntity::serverTick);
  }
  
  public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (player.preventsBlockDrops() && serverLevel.getGameRules().get(GameRules.BLOCK_DROPS)) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof BeehiveBlockEntity) {
          BeehiveBlockEntity beehiveBlockEntity = (BeehiveBlockEntity)blockEntity;
          int honeyLevel = (Integer)state.getValue(HONEY_LEVEL);
          boolean hasBees = !beehiveBlockEntity.isEmpty();
          if (hasBees || honeyLevel > 0) {
            ItemStack itemStack = new ItemStack(this);
            itemStack.applyComponents(beehiveBlockEntity.collectComponents());
            itemStack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(HONEY_LEVEL, Integer.valueOf(honeyLevel)));
            ItemEntity entity = new ItemEntity(level, (double)pos.getX(), (double)pos.getY(), (double)pos.getZ(), itemStack);
            entity.setDefaultPickUpDelay();
            level.addFreshEntity(entity);
          } 
        } 
      } 
    } 
    return super.playerWillDestroy(level, pos, state, player);
  }
  
  protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
    Entity entity = params.<Entity>getOptionalParameter(LootContextParams.THIS_ENTITY);
    if (entity instanceof net.minecraft.world.entity.item.PrimedTnt || entity instanceof net.minecraft.world.entity.monster.Creeper || entity instanceof net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull || entity instanceof net.minecraft.world.entity.boss.wither.WitherBoss || entity instanceof net.minecraft.world.entity.vehicle.minecart.MinecartTNT) {
      BlockEntity blockEntity = params.<BlockEntity>getOptionalParameter(LootContextParams.BLOCK_ENTITY);
      if (blockEntity instanceof BeehiveBlockEntity) {
        BeehiveBlockEntity beehiveBlockEntity = (BeehiveBlockEntity)blockEntity;
        beehiveBlockEntity.emptyAllLivingFromHive(null, state, BeehiveBlockEntity.BeeReleaseStatus.EMERGENCY);
      } 
    } 
    return super.getDrops(state, params);
  }
  
  protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
    ItemStack itemStack = super.getCloneItemStack(level, pos, state, includeData);
    if (includeData)
      itemStack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(HONEY_LEVEL, (Integer)state.getValue(HONEY_LEVEL))); 
    return itemStack;
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (level.getBlockState(neighbourPos).getBlock() instanceof FireBlock) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity instanceof BeehiveBlockEntity) {
        BeehiveBlockEntity beehiveBlockEntity = (BeehiveBlockEntity)blockEntity;
        beehiveBlockEntity.emptyAllLivingFromHive(null, state, BeehiveBlockEntity.BeeReleaseStatus.EMERGENCY);
      } 
    } 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  public BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  public BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
}
