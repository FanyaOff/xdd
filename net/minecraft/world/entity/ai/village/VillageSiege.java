package net.minecraft.world.entity.ai.village;

import com.mojang.logging.LogUtils;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.CustomSpawner;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public class VillageSiege implements CustomSpawner {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private boolean hasSetupSiege;
  
  private State siegeState = State.SIEGE_DONE;
  
  private int zombiesToSpawn;
  
  private int nextSpawnTime;
  
  private int spawnX;
  
  private int spawnY;
  
  private int spawnZ;
  
  private enum State {
    SIEGE_CAN_ACTIVATE, SIEGE_TONIGHT, SIEGE_DONE;
  }
  
  public void tick(ServerLevel level, boolean spawnEnemies) {
    if (level.isBrightOutside() || !spawnEnemies) {
      this.siegeState = State.SIEGE_DONE;
      this.hasSetupSiege = false;
      return;
    } 
    Optional<Holder<WorldClock>> defaultClock = level.dimensionType().defaultClock();
    if (defaultClock.isPresent() && level.clockManager().isAtTimeMarker(defaultClock.get(), ClockTimeMarkers.ROLL_VILLAGE_SIEGE))
      this.siegeState = (level.getRandom().nextInt(10) == 0) ? State.SIEGE_TONIGHT : State.SIEGE_DONE; 
    if (this.siegeState == State.SIEGE_DONE)
      return; 
    if (!this.hasSetupSiege)
      if (tryToSetupSiege(level)) {
        this.hasSetupSiege = true;
      } else {
        return;
      }  
    if (this.nextSpawnTime > 0) {
      this.nextSpawnTime--;
      return;
    } 
    this.nextSpawnTime = 2;
    if (this.zombiesToSpawn > 0) {
      trySpawn(level);
      this.zombiesToSpawn--;
    } else {
      this.siegeState = State.SIEGE_DONE;
    } 
  }
  
  private boolean tryToSetupSiege(ServerLevel level) {
    RandomSource random = level.getRandom();
    for (Player player : level.players()) {
      if (!player.isSpectator()) {
        BlockPos center = player.blockPosition();
        if (!level.isVillage(center) || level.getBiome(center).is(BiomeTags.WITHOUT_ZOMBIE_SIEGES))
          continue; 
        for (int i = 0; i < 10; i++) {
          float angle = random.nextFloat() * 6.2831855F;
          this.spawnX = center.getX() + Mth.floor(Mth.cos((double)angle) * 32.0F);
          this.spawnY = center.getY();
          this.spawnZ = center.getZ() + Mth.floor(Mth.sin((double)angle) * 32.0F);
          if (findRandomSpawnPos(level, new BlockPos(this.spawnX, this.spawnY, this.spawnZ)) != null) {
            this.nextSpawnTime = 0;
            this.zombiesToSpawn = 20;
            break;
          } 
        } 
        return true;
      } 
    } 
    return false;
  }
  
  private void trySpawn(ServerLevel level) {
    Zombie zombie;
    Vec3 spawnPos = findRandomSpawnPos(level, new BlockPos(this.spawnX, this.spawnY, this.spawnZ));
    if (spawnPos == null)
      return; 
    try {
      zombie = new Zombie(level);
      zombie.finalizeSpawn(level, level.getCurrentDifficultyAt(zombie.blockPosition()), EntitySpawnReason.EVENT, null);
    } catch (Exception e) {
      LOGGER.warn("Failed to create zombie for village siege at {}", spawnPos, e);
      return;
    } 
    zombie.snapTo(spawnPos.x, spawnPos.y, spawnPos.z, level.getRandom().nextFloat() * 360.0F, 0.0F);
    level.addFreshEntityWithPassengers(zombie);
  }
  
  private Vec3 findRandomSpawnPos(ServerLevel level, BlockPos pos) {
    RandomSource random = level.getRandom();
    for (int i = 0; i < 10; i++) {
      int x = pos.getX() + random.nextInt(16) - 8;
      int z = pos.getZ() + random.nextInt(16) - 8;
      int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
      BlockPos offset = new BlockPos(x, y, z);
      if (level.isVillage(offset))
        if (Monster.checkMonsterSpawnRules(EntityTypes.ZOMBIE, level, EntitySpawnReason.EVENT, offset, random))
          return Vec3.atBottomCenterOf(offset);  
    } 
    return null;
  }
}
