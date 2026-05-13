package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import net.minecraft.world.level.block.state.pattern.BlockPatternBuilder;
import net.minecraft.world.level.block.state.predicate.BlockStatePredicate;

public class WitherSkullBlock extends SkullBlock {
  public static final MapCodec<WitherSkullBlock> CODEC = simpleCodec(WitherSkullBlock::new);
  
  private static BlockPattern witherPatternFull;
  
  private static BlockPattern witherPatternBase;
  
  public MapCodec<WitherSkullBlock> codec() {
    return CODEC;
  }
  
  protected WitherSkullBlock(BlockBehaviour.Properties properties) {
    super(SkullBlock.Types.WITHER_SKELETON, properties);
  }
  
  public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack itemStack) {
    checkSpawn(level, pos);
  }
  
  public static void checkSpawn(Level level, BlockPos pos) {
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof SkullBlockEntity) {
      SkullBlockEntity placedSkull = (SkullBlockEntity)blockEntity;
      checkSpawn(level, pos, placedSkull);
    } 
  }
  
  public static void checkSpawn(Level level, BlockPos pos, SkullBlockEntity placedSkull) {
    if (level.isClientSide())
      return; 
    BlockState blockState = placedSkull.getBlockState();
    boolean correctBlock = (blockState.is(Blocks.WITHER_SKELETON_SKULL) || blockState.is(Blocks.WITHER_SKELETON_WALL_SKULL));
    if (!correctBlock || pos.getY() < level.getMinY() || level.getDifficulty() == Difficulty.PEACEFUL)
      return; 
    BlockPattern.BlockPatternMatch match = getOrCreateWitherFull().find(level, pos);
    if (match == null)
      return; 
    WitherBoss witherBoss = EntityTypes.WITHER.create(level, EntitySpawnReason.TRIGGERED);
    if (witherBoss != null) {
      CarvedPumpkinBlock.clearPatternBlocks(level, match);
      BlockPos spawnPos = match.getBlock(1, 2, 0).getPos();
      witherBoss.snapTo((double)spawnPos.getX() + 0.5D, (double)spawnPos.getY() + 0.55D, (double)spawnPos.getZ() + 0.5D, (match.getForwards().getAxis() == Direction.Axis.X) ? 0.0F : 90.0F, 0.0F);
      witherBoss.yBodyRot = (match.getForwards().getAxis() == Direction.Axis.X) ? 0.0F : 90.0F;
      witherBoss.makeInvulnerable();
      for (ServerPlayer player : level.<ServerPlayer>getEntitiesOfClass(ServerPlayer.class, witherBoss.getBoundingBox().inflate(50.0D)))
        CriteriaTriggers.SUMMONED_ENTITY.trigger(player, witherBoss); 
      level.addFreshEntity(witherBoss);
      CarvedPumpkinBlock.updatePatternBlocks(level, match);
    } 
  }
  
  public static boolean canSpawnMob(Level level, BlockPos pos, ItemStack itemStack) {
    if (itemStack.is(Items.WITHER_SKELETON_SKULL) && pos.getY() >= level.getMinY() + 2 && level.getDifficulty() != Difficulty.PEACEFUL && !level.isClientSide())
      return (getOrCreateWitherBase().find(level, pos) != null); 
    return false;
  }
  
  private static BlockPattern getOrCreateWitherFull() {
    if (witherPatternFull == null)
      witherPatternFull = BlockPatternBuilder.start().aisle("^^^", "###", "~#~").where('#', block -> block.getState().is(BlockTags.WITHER_SUMMON_BASE_BLOCKS)).where('^', BlockInWorld.hasState(BlockStatePredicate.forBlock(Blocks.WITHER_SKELETON_SKULL).or(BlockStatePredicate.forBlock(Blocks.WITHER_SKELETON_WALL_SKULL)))).where('~', block -> block.getState().isAir()).build(); 
    return witherPatternFull;
  }
  
  private static BlockPattern getOrCreateWitherBase() {
    if (witherPatternBase == null)
      witherPatternBase = BlockPatternBuilder.start().aisle("   ", "###", "~#~").where('#', block -> block.getState().is(BlockTags.WITHER_SUMMON_BASE_BLOCKS)).where('~', block -> block.getState().isAir()).build(); 
    return witherPatternBase;
  }
}
