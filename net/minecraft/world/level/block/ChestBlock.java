package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.floats.Float2FloatFunction;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ChestBlock extends AbstractChestBlock<ChestBlockEntity> implements SimpleWaterloggedBlock {
  public static final MapCodec<ChestBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        BuiltInRegistries.SOUND_EVENT.byNameCodec().fieldOf("open_sound").forGetter(ChestBlock::getOpenChestSound), (App)
        BuiltInRegistries.SOUND_EVENT.byNameCodec().fieldOf("close_sound").forGetter(ChestBlock::getCloseChestSound), 
        (App)propertiesCodec())
      .apply((Applicative)i, (openSound, closeSound, p) -> new ChestBlock(() -> BlockEntityTypes.CHEST, openSound, closeSound, p)));
  
  public MapCodec<? extends ChestBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
  
  public static final EnumProperty<ChestType> TYPE = BlockStateProperties.CHEST_TYPE;
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  public static final int EVENT_SET_OPEN_COUNT = 1;
  
  private static final VoxelShape SHAPE = Block.column(14.0D, 0.0D, 14.0D);
  
  private static final Map<Direction, VoxelShape> HALF_SHAPES = Shapes.rotateHorizontal(Block.boxZ(14.0D, 0.0D, 14.0D, 0.0D, 15.0D));
  
  private final SoundEvent openSound;
  
  private final SoundEvent closeSound;
  
  protected ChestBlock(Supplier<BlockEntityType<? extends ChestBlockEntity>> blockEntityType, SoundEvent openSound, SoundEvent closeSound, BlockBehaviour.Properties properties) {
    super(properties, blockEntityType);
    this.openSound = openSound;
    this.closeSound = closeSound;
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TYPE, ChestType.SINGLE).setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  public static DoubleBlockCombiner.BlockType getBlockType(BlockState state) {
    ChestType type = (ChestType)state.getValue(TYPE);
    if (type == ChestType.SINGLE)
      return DoubleBlockCombiner.BlockType.SINGLE; 
    if (type == ChestType.RIGHT)
      return DoubleBlockCombiner.BlockType.FIRST; 
    return DoubleBlockCombiner.BlockType.SECOND;
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    if (chestCanConnectTo(neighbourState) && directionToNeighbour.getAxis().isHorizontal()) {
      ChestType neighbourType = (ChestType)neighbourState.getValue(TYPE);
      if (state.getValue(TYPE) == ChestType.SINGLE && neighbourType != ChestType.SINGLE && 
        state.getValue(FACING) == neighbourState.getValue(FACING) && getConnectedDirection(neighbourState) == directionToNeighbour.getOpposite())
        return state.setValue(TYPE, neighbourType.getOpposite()); 
    } else if (getConnectedDirection(state) == directionToNeighbour) {
      return state.setValue(TYPE, ChestType.SINGLE);
    } 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  public boolean chestCanConnectTo(BlockState blockState) {
    return blockState.is(this);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    switch ((ChestType)state.getValue(TYPE)) {
      default:
        throw new MatchException(null, null);
      case SINGLE:
      
      case LEFT:
      case RIGHT:
        break;
    } 
    return 
      
      HALF_SHAPES.get(getConnectedDirection(state));
  }
  
  public static Direction getConnectedDirection(BlockState state) {
    Direction facing = (Direction)state.getValue(FACING);
    return (state.getValue(TYPE) == ChestType.LEFT) ? facing.getClockWise() : facing.getCounterClockWise();
  }
  
  public static BlockPos getConnectedBlockPos(BlockPos pos, BlockState state) {
    Direction connectedDirection = getConnectedDirection(state);
    return pos.relative(connectedDirection);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    ChestType type = ChestType.SINGLE;
    Direction facingDirection = context.getHorizontalDirection().getOpposite();
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    boolean secondaryUse = context.isSecondaryUseActive();
    Direction clickedFace = context.getClickedFace();
    if (clickedFace.getAxis().isHorizontal() && secondaryUse) {
      Direction neighbourFacing = candidatePartnerFacing(context.getLevel(), context.getClickedPos(), clickedFace.getOpposite());
      if (neighbourFacing != null && neighbourFacing.getAxis() != clickedFace.getAxis()) {
        facingDirection = neighbourFacing;
        type = (facingDirection.getCounterClockWise() == clickedFace.getOpposite()) ? ChestType.RIGHT : ChestType.LEFT;
      } 
    } 
    if (type == ChestType.SINGLE && !secondaryUse)
      type = getChestType(context.getLevel(), context.getClickedPos(), facingDirection); 
    return defaultBlockState().setValue(FACING, facingDirection).setValue(TYPE, type).setValue(WATERLOGGED, Boolean.valueOf(replacedFluidState.is(Fluids.WATER)));
  }
  
  protected ChestType getChestType(Level level, BlockPos pos, Direction facingDirection) {
    if (facingDirection == candidatePartnerFacing(level, pos, facingDirection.getClockWise()))
      return ChestType.LEFT; 
    if (facingDirection == candidatePartnerFacing(level, pos, facingDirection.getCounterClockWise()))
      return ChestType.RIGHT; 
    return ChestType.SINGLE;
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  private Direction candidatePartnerFacing(Level level, BlockPos pos, Direction neighbourDirection) {
    BlockState state = level.getBlockState(pos.relative(neighbourDirection));
    return (chestCanConnectTo(state) && state.getValue(TYPE) == ChestType.SINGLE) ? (Direction)state.getValue(FACING) : null;
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    Containers.updateNeighboursAfterDestroy(state, level, pos);
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      MenuProvider menuProvider = getMenuProvider(state, level, pos);
      if (menuProvider != null) {
        player.openMenu(menuProvider);
        player.awardStat(getOpenChestStat());
        PiglinAi.angerNearbyPiglins(serverLevel, player, true);
      } 
    } 
    return InteractionResult.SUCCESS;
  }
  
  protected Stat<Identifier> getOpenChestStat() {
    return Stats.CUSTOM.get(Stats.OPEN_CHEST);
  }
  
  public BlockEntityType<? extends ChestBlockEntity> blockEntityType() {
    return this.blockEntityType.get();
  }
  
  private static final DoubleBlockCombiner.Combiner<ChestBlockEntity, Optional<Container>> CHEST_COMBINER = new DoubleBlockCombiner.Combiner<>() {
      public Optional<Container> acceptDouble(ChestBlockEntity first, ChestBlockEntity second) {
        return Optional.of(new CompoundContainer(first, second));
      }
      
      public Optional<Container> acceptSingle(ChestBlockEntity single) {
        return Optional.of(single);
      }
      
      public Optional<Container> acceptNone() {
        return Optional.empty();
      }
    };
  
  public static Container getContainer(ChestBlock block, BlockState state, Level level, BlockPos pos, boolean ignoreBeingBlocked) {
    return block.combine(state, level, pos, ignoreBeingBlocked).<Optional<Container>>apply(CHEST_COMBINER).orElse(null);
  }
  
  public DoubleBlockCombiner.NeighborCombineResult<? extends ChestBlockEntity> combine(BlockState state, Level level, BlockPos pos, boolean ignoreBeingBlocked) {
    BiPredicate<LevelAccessor, BlockPos> predicate;
    if (ignoreBeingBlocked) {
      predicate = ((levelAccessor, blockPos) -> false);
    } else {
      predicate = ChestBlock::isChestBlockedAt;
    } 
    return DoubleBlockCombiner.combineWithNeigbour(this.blockEntityType.get(), ChestBlock::getBlockType, ChestBlock::getConnectedDirection, FACING, state, level, pos, predicate);
  }
  
  private static final DoubleBlockCombiner.Combiner<ChestBlockEntity, Optional<MenuProvider>> MENU_PROVIDER_COMBINER = new DoubleBlockCombiner.Combiner<>() {
      public Optional<MenuProvider> acceptDouble(final ChestBlockEntity first, final ChestBlockEntity second) {
        final Container container = new CompoundContainer(first, second);
        return Optional.of(new MenuProvider(this) {
              public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
                if (first.canOpen(player) && second.canOpen(player)) {
                  first.unpackLootTable(inventory.player);
                  second.unpackLootTable(inventory.player);
                  return ChestMenu.sixRows(containerId, inventory, container);
                } 
                Direction connectedDirection = ChestBlock.getConnectedDirection(first.getBlockState());
                Vec3 firstCenter = Vec3.atCenterOf(first.getBlockPos());
                Vec3 centerBetweenChests = firstCenter.add((double)connectedDirection.getStepX() / 2.0D, 0.0D, (double)connectedDirection.getStepZ() / 2.0D);
                BaseContainerBlockEntity.sendChestLockedNotifications(centerBetweenChests, player, getDisplayName());
                return null;
              }
              
              public Component getDisplayName() {
                if (first.hasCustomName())
                  return first.getDisplayName(); 
                if (second.hasCustomName())
                  return second.getDisplayName(); 
                return Component.translatable("container.chestDouble");
              }
            });
      }
      
      public Optional<MenuProvider> acceptSingle(ChestBlockEntity single) {
        return Optional.of(single);
      }
      
      public Optional<MenuProvider> acceptNone() {
        return Optional.empty();
      }
    };
  
  protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
    return combine(state, level, pos, false).<Optional<MenuProvider>>apply(MENU_PROVIDER_COMBINER).orElse(null);
  }
  
  public static DoubleBlockCombiner.Combiner<ChestBlockEntity, Float2FloatFunction> opennessCombiner(final LidBlockEntity entity) {
    return new DoubleBlockCombiner.Combiner<>() {
        public Float2FloatFunction acceptDouble(ChestBlockEntity first, ChestBlockEntity second) {
          return partialTickTime -> Math.max(first.getOpenNess(partialTickTime), second.getOpenNess(partialTickTime));
        }
        
        public Float2FloatFunction acceptSingle(ChestBlockEntity single) {
          Objects.requireNonNull(single);
          return single::getOpenNess;
        }
        
        public Float2FloatFunction acceptNone() {
          Objects.requireNonNull(entity);
          return entity::getOpenNess;
        }
      };
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new ChestBlockEntity(worldPosition, blockState);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    return level.isClientSide() ? createTickerHelper(type, (BlockEntityType)blockEntityType(), ChestBlockEntity::lidAnimateTick) : null;
  }
  
  public static boolean isChestBlockedAt(LevelAccessor level, BlockPos pos) {
    return (isBlockedChestByBlock(level, pos) || isCatSittingOnChest(level, pos));
  }
  
  private static boolean isBlockedChestByBlock(BlockGetter level, BlockPos pos) {
    BlockPos above = pos.above();
    return level.getBlockState(above).isRedstoneConductor(level, above);
  }
  
  private static boolean isCatSittingOnChest(LevelAccessor level, BlockPos pos) {
    List<Cat> cats = level.getEntitiesOfClass(Cat.class, new AABB((double)pos.getX(), (double)(pos.getY() + 1), (double)pos.getZ(), (double)(pos.getX() + 1), (double)(pos.getY() + 2), (double)(pos.getZ() + 1)));
    if (!cats.isEmpty())
      for (Cat cat : cats) {
        if (cat.isInSittingPose())
          return true; 
      }  
    return false;
  }
  
  protected boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }
  
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    return AbstractContainerMenu.getRedstoneSignalFromContainer(getContainer(this, state, level, pos, false));
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, TYPE, WATERLOGGED);
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof ChestBlockEntity) {
      ChestBlockEntity chestBlockEntity = (ChestBlockEntity)blockEntity;
      chestBlockEntity.recheckOpen();
    } 
  }
  
  public SoundEvent getOpenChestSound() {
    return this.openSound;
  }
  
  public SoundEvent getCloseChestSound() {
    return this.closeSound;
  }
}
