package net.minecraft.world.level.block;

import com.google.common.collect.Maps;
import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.util.TriState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class FlowerPotBlock extends Block {
  public static final MapCodec<FlowerPotBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        BuiltInRegistries.BLOCK.byNameCodec().fieldOf("potted").forGetter(b -> b.potted), 
        (App)propertiesCodec())
      .apply((Applicative)i, FlowerPotBlock::new));
  
  public MapCodec<FlowerPotBlock> codec() {
    return CODEC;
  }
  
  private static final Map<Block, Block> POTTED_BY_CONTENT = Maps.newHashMap();
  
  private static final VoxelShape SHAPE = Block.column(6.0D, 0.0D, 6.0D);
  
  private final Block potted;
  
  public FlowerPotBlock(Block potted, BlockBehaviour.Properties properties) {
    super(properties);
    this.potted = potted;
    POTTED_BY_CONTENT.put(potted, this);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    Item item = itemStack.getItem();
    BlockItem blockItem = (BlockItem)item;
    BlockState newContents = ((item instanceof BlockItem) ? POTTED_BY_CONTENT.getOrDefault(blockItem.getBlock(), Blocks.AIR) : Blocks.AIR).defaultBlockState();
    if (newContents.isAir())
      return InteractionResult.TRY_WITH_EMPTY_HAND; 
    if (!isEmpty())
      return InteractionResult.CONSUME; 
    level.setBlock(pos, newContents, 3);
    level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
    player.awardStat(Stats.POT_FLOWER);
    itemStack.consume(1, player);
    return InteractionResult.SUCCESS;
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    if (isEmpty())
      return InteractionResult.CONSUME; 
    ItemStack plant = new ItemStack(this.potted);
    if (!player.addItem(plant))
      player.drop(plant, false); 
    level.setBlock(pos, Blocks.FLOWER_POT.defaultBlockState(), 3);
    level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
    return InteractionResult.SUCCESS;
  }
  
  protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
    if (isEmpty())
      return super.getCloneItemStack(level, pos, state, includeData); 
    return new ItemStack(this.potted);
  }
  
  private boolean isEmpty() {
    return (this.potted == Blocks.AIR);
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour == Direction.DOWN && !state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  public Block getPotted() {
    return this.potted;
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
  
  protected boolean isRandomlyTicking(BlockState state) {
    return (state.is(Blocks.POTTED_OPEN_EYEBLOSSOM) || state.is(Blocks.POTTED_CLOSED_EYEBLOSSOM));
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (isRandomlyTicking(state)) {
      boolean isOpen = (this.potted == Blocks.OPEN_EYEBLOSSOM);
      boolean shouldBeOpen = level.environmentAttributes().<TriState>getValue(EnvironmentAttributes.EYEBLOSSOM_OPEN, pos).toBoolean(isOpen);
      if (isOpen != shouldBeOpen) {
        level.setBlock(pos, opposite(state), 3);
        EyeblossomBlock.Type newType = EyeblossomBlock.Type.fromBoolean(isOpen).transform();
        newType.spawnTransformParticle(level, pos, random);
        level.playSound(null, pos, newType.longSwitchSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
      } 
    } 
    super.randomTick(state, level, pos, random);
  }
  
  public BlockState opposite(BlockState state) {
    if (state.is(Blocks.POTTED_OPEN_EYEBLOSSOM))
      return Blocks.POTTED_CLOSED_EYEBLOSSOM.defaultBlockState(); 
    if (state.is(Blocks.POTTED_CLOSED_EYEBLOSSOM))
      return Blocks.POTTED_OPEN_EYEBLOSSOM.defaultBlockState(); 
    return state;
  }
}
