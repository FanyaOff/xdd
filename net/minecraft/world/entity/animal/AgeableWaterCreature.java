package net.minecraft.world.entity.animal;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.PathType;

public abstract class AgeableWaterCreature extends AgeableMob {
  protected AgeableWaterCreature(EntityType<? extends AgeableWaterCreature> type, Level level) {
    super((EntityType)type, level);
    setPathfindingMalus(PathType.WATER, 0.0F);
  }
  
  public boolean checkSpawnObstruction(LevelReader level) {
    return level.isUnobstructed(this);
  }
  
  public int getAmbientSoundInterval() {
    return 120;
  }
  
  public int getBaseExperienceReward(ServerLevel level) {
    return 1 + this.random.nextInt(3);
  }
  
  protected void handleAirSupply(int preTickAirSupply) {
    if (isAlive() && !isInWater()) {
      setAirSupply(preTickAirSupply - 1);
      if (shouldTakeDrowningDamage()) {
        setAirSupply(0);
        hurt(damageSources().drown(), 2.0F);
      } 
    } else {
      setAirSupply(300);
    } 
  }
  
  public void baseTick() {
    int airSupply = getAirSupply();
    super.baseTick();
    handleAirSupply(airSupply);
  }
  
  public boolean isPushedByFluid() {
    return false;
  }
  
  public boolean canBeLeashed() {
    return false;
  }
  
  public static boolean checkSurfaceAgeableWaterCreatureSpawnRules(EntityType<? extends AgeableWaterCreature> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    int seaLevel = level.getSeaLevel();
    int minSpawnLevel = seaLevel - 13;
    return (pos.getY() >= minSpawnLevel && 
      pos.getY() <= seaLevel && 
      level.getFluidState(pos.below()).is(FluidTags.WATER) && 
      level.getBlockState(pos.above()).is(Blocks.WATER));
  }
}
