package net.minecraft.world.entity.animal.fish;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.PathType;

public abstract class WaterAnimal extends PathfinderMob {
  public static final int AMBIENT_SOUND_INTERVAL = 120;
  
  protected WaterAnimal(EntityType<? extends WaterAnimal> type, Level level) {
    super((EntityType)type, level);
    setPathfindingMalus(PathType.WATER, 0.0F);
  }
  
  public boolean checkSpawnObstruction(LevelReader level) {
    return level.isUnobstructed(this);
  }
  
  public int getAmbientSoundInterval() {
    return 120;
  }
  
  protected int getBaseExperienceReward(ServerLevel level) {
    return 1 + this.random.nextInt(3);
  }
  
  protected void handleAirSupply(ServerLevel level, int preTickAirSupply) {
    if (isAlive() && !isInWater()) {
      setAirSupply(preTickAirSupply - 1);
      if (shouldTakeDrowningDamage()) {
        setAirSupply(0);
        hurtServer(level, damageSources().drown(), 2.0F);
      } 
    } else {
      setAirSupply(300);
    } 
  }
  
  public void baseTick() {
    int airSupply = getAirSupply();
    super.baseTick();
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      handleAirSupply(serverLevel, airSupply);
    } 
  }
  
  public boolean isPushedByFluid() {
    return false;
  }
  
  public boolean canBeLeashed() {
    return false;
  }
  
  public static boolean checkSurfaceWaterAnimalSpawnRules(EntityType<? extends WaterAnimal> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    int seaLevel = level.getSeaLevel();
    int minSpawnLevel = seaLevel - 13;
    return (pos.getY() >= minSpawnLevel && 
      pos.getY() <= seaLevel && 
      level.getFluidState(pos.below()).is(FluidTags.WATER) && 
      level.getBlockState(pos.above()).is(Blocks.WATER));
  }
}
