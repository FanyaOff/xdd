package net.minecraft.world.entity.ai.goal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

public class RemoveBlockGoal extends MoveToBlockGoal {
  private final Block blockToRemove;
  
  private final Mob removerMob;
  
  private int ticksSinceReachedGoal;
  
  private static final int WAIT_AFTER_BLOCK_FOUND = 20;
  
  public RemoveBlockGoal(Block blockToRemove, PathfinderMob mob, double speedModifier, int verticalSearchRange) {
    super(mob, speedModifier, 24, verticalSearchRange);
    this.blockToRemove = blockToRemove;
    this.removerMob = mob;
  }
  
  public boolean canUse() {
    if (!getServerLevel(this.removerMob).getGameRules().get(GameRules.MOB_GRIEFING))
      return false; 
    if (this.nextStartTick > 0) {
      this.nextStartTick--;
      return false;
    } 
    if (findNearestBlock()) {
      this.nextStartTick = reducedTickDelay(20);
      return true;
    } 
    this.nextStartTick = nextStartTick(this.mob);
    return false;
  }
  
  public void stop() {
    super.stop();
    this.removerMob.fallDistance = 1.0D;
  }
  
  public void start() {
    super.start();
    this.ticksSinceReachedGoal = 0;
  }
  
  public void playDestroyProgressSound(LevelAccessor level, BlockPos pos) {}
  
  public void playBreakSound(Level level, BlockPos pos) {}
  
  public void tick() {
    super.tick();
    Level level = this.removerMob.level();
    BlockPos mobPos = this.removerMob.blockPosition();
    BlockPos eatPos = getPosWithBlock(mobPos, level);
    RandomSource random = this.removerMob.getRandom();
    if (isReachedTarget() && eatPos != null) {
      if (this.ticksSinceReachedGoal > 0) {
        Vec3 movement = this.removerMob.getDeltaMovement();
        this.removerMob.setDeltaMovement(movement.x, 0.3D, movement.z);
        if (level instanceof ServerLevel) {
          ServerLevel serverLevel = (ServerLevel)level;
          serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.EGG), 
              
              (double)eatPos.getX() + 0.5D, 
              (double)eatPos.getY() + 0.7D, 
              (double)eatPos.getZ() + 0.5D, 3, (
              
              (double)random.nextFloat() - 0.5D) * 0.08D, (
              (double)random.nextFloat() - 0.5D) * 0.08D, (
              (double)random.nextFloat() - 0.5D) * 0.08D, 0.15000000596046448D);
        } 
      } 
      if (this.ticksSinceReachedGoal % 2 == 0) {
        Vec3 movement = this.removerMob.getDeltaMovement();
        this.removerMob.setDeltaMovement(movement.x, -0.3D, movement.z);
        if (this.ticksSinceReachedGoal % 6 == 0)
          playDestroyProgressSound(level, this.blockPos); 
      } 
      if (this.ticksSinceReachedGoal > 60) {
        level.removeBlock(eatPos, false);
        if (!level.isClientSide()) {
          for (int i = 0; i < 20; i++) {
            double xa = random.nextGaussian() * 0.02D;
            double ya = random.nextGaussian() * 0.02D;
            double za = random.nextGaussian() * 0.02D;
            ((ServerLevel)level).sendParticles(ParticleTypes.POOF, (double)eatPos.getX() + 0.5D, (double)eatPos.getY(), (double)eatPos.getZ() + 0.5D, 1, xa, ya, za, 0.15000000596046448D);
          } 
          playBreakSound(level, eatPos);
        } 
      } 
      this.ticksSinceReachedGoal++;
    } 
  }
  
  private BlockPos getPosWithBlock(BlockPos pos, BlockGetter level) {
    if (level.getBlockState(pos).is(this.blockToRemove))
      return pos; 
    BlockPos[] neighbours = { pos.below(), pos.west(), pos.east(), pos.north(), pos.south(), pos.below().below() };
    for (BlockPos neighborPos : neighbours) {
      if (level.getBlockState(neighborPos).is(this.blockToRemove))
        return neighborPos; 
    } 
    return null;
  }
  
  protected boolean isValidTarget(LevelReader level, BlockPos pos) {
    ChunkAccess chunk = level.getChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()), ChunkStatus.FULL, false);
    if (chunk != null)
      return (chunk.getBlockState(pos).is(this.blockToRemove) && chunk.getBlockState(pos.above()).isAir() && chunk.getBlockState(pos.above(2)).isAir()); 
    return false;
  }
}
