package net.minecraft.world.level.block.entity.trialspawner;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OminousItemSpawner;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public enum TrialSpawnerState implements StringRepresentable {
  INACTIVE("inactive", 0, ParticleEmission.NONE, -1.0D, false),
  WAITING_FOR_PLAYERS("waiting_for_players", 4, ParticleEmission.SMALL_FLAMES, 200.0D, true),
  ACTIVE("active", 8, ParticleEmission.FLAMES_AND_SMOKE, 1000.0D, true),
  WAITING_FOR_REWARD_EJECTION("waiting_for_reward_ejection", 8, ParticleEmission.SMALL_FLAMES, -1.0D, false),
  EJECTING_REWARD("ejecting_reward", 8, ParticleEmission.SMALL_FLAMES, -1.0D, false),
  COOLDOWN("cooldown", 0, ParticleEmission.SMOKE_INSIDE_AND_TOP_FACE, -1.0D, false);
  
  private static final int TIME_BETWEEN_EACH_EJECTION = Mth.floor(30.0F);
  
  private static final float DELAY_BEFORE_EJECT_AFTER_KILLING_LAST_MOB = 40.0F;
  
  private final String name;
  
  private final int lightLevel;
  
  private final double spinningMobSpeed;
  
  private final ParticleEmission particleEmission;
  
  private final boolean isCapableOfSpawning;
  
  TrialSpawnerState(String name, int lightLevel, ParticleEmission particleEmission, double spinningMobSpeed, boolean isCapableOfSpawning) {
    this.name = name;
    this.lightLevel = lightLevel;
    this.particleEmission = particleEmission;
    this.spinningMobSpeed = spinningMobSpeed;
    this.isCapableOfSpawning = isCapableOfSpawning;
  }
  
  TrialSpawnerState tickAndGetNext(BlockPos spawnerPos, TrialSpawner trialSpawner, ServerLevel serverLevel) {
    assert false : "Decompilation failed at line #60 -> offsets [0]";
    assert false : "Decompilation failed at line #61 -> offsets [6]";
    assert false : "Decompilation failed at line #63 -> offsets [12]";
    assert false : "Decompilation failed at line #64 -> offsets [18, 551]";
    assert false : "Decompilation failed at line #65 -> offsets [70]";
    assert false : "Decompilation failed at line #66 -> offsets [83]";
    assert false : "Decompilation failed at line #67 -> offsets [87]";
    assert false : "Decompilation failed at line #69 -> offsets [93]";
    assert false : "Decompilation failed at line #70 -> offsets [101]";
    assert false : "Decompilation failed at line #71 -> offsets [106]";
    assert false : "Decompilation failed at line #73 -> offsets [110]";
    assert false : "Decompilation failed at line #74 -> offsets [121]";
    assert false : "Decompilation failed at line #76 -> offsets [127]";
    assert false : "Decompilation failed at line #77 -> offsets [135]";
    assert false : "Decompilation failed at line #78 -> offsets [148]";
    assert false : "Decompilation failed at line #79 -> offsets [152]";
    assert false : "Decompilation failed at line #82 -> offsets [158]";
    assert false : "Decompilation failed at line #83 -> offsets [166]";
    assert false : "Decompilation failed at line #84 -> offsets [171]";
    assert false : "Decompilation failed at line #87 -> offsets [177]";
    assert false : "Decompilation failed at line #88 -> offsets [188]";
    assert false : "Decompilation failed at line #91 -> offsets [194]";
    assert false : "Decompilation failed at line #92 -> offsets [202]";
    assert false : "Decompilation failed at line #94 -> offsets [210]";
    assert false : "Decompilation failed at line #95 -> offsets [217]";
    assert false : "Decompilation failed at line #98 -> offsets [224]";
    assert false : "Decompilation failed at line #99 -> offsets [236]";
    assert false : "Decompilation failed at line #100 -> offsets [244]";
    assert false : "Decompilation failed at line #101 -> offsets [259]";
    assert false : "Decompilation failed at line #102 -> offsets [265]";
    assert false : "Decompilation failed at line #103 -> offsets [271]";
    assert false : "Decompilation failed at line #105 -> offsets [277]";
    assert false : "Decompilation failed at line #106 -> offsets [290]";
    assert false : "Decompilation failed at line #118 -> offsets [312]";
    assert false : "Decompilation failed at line #121 -> offsets [316]";
    assert false : "Decompilation failed at line #122 -> offsets [331]";
    assert false : "Decompilation failed at line #123 -> offsets [343]";
    assert false : "Decompilation failed at line #125 -> offsets [349]";
    assert false : "Decompilation failed at line #128 -> offsets [353]";
    assert false : "Decompilation failed at line #129 -> offsets [370]";
    assert false : "Decompilation failed at line #132 -> offsets [374]";
    assert false : "Decompilation failed at line #133 -> offsets [387]";
    assert false : "Decompilation failed at line #134 -> offsets [399]";
    assert false : "Decompilation failed at line #135 -> offsets [407]";
    assert false : "Decompilation failed at line #138 -> offsets [413]";
    assert false : "Decompilation failed at line #139 -> offsets [424]";
    assert false : "Decompilation failed at line #142 -> offsets [439]";
    assert false : "Decompilation failed at line #143 -> offsets [455]";
    assert false : "Decompilation failed at line #144 -> offsets [481]";
    assert false : "Decompilation failed at line #147 -> offsets [485]";
    assert false : "Decompilation failed at line #148 -> offsets [493]";
    assert false : "Decompilation failed at line #150 -> offsets [506]";
    assert false : "Decompilation failed at line #151 -> offsets [512]";
    assert false : "Decompilation failed at line #152 -> offsets [518]";
    assert false : "Decompilation failed at line #153 -> offsets [524]";
    assert false : "Decompilation failed at line #154 -> offsets [533]";
    assert false : "Decompilation failed at line #155 -> offsets [539]";
    assert false : "Decompilation failed at line #156 -> offsets [544]";
    assert false : "Decompilation failed at line #158 -> offsets [550]";
  }
  
  private void spawnOminousOminousItemSpawner(ServerLevel level, BlockPos trialSpawnerPos, TrialSpawner trialSpawner) {
    TrialSpawnerStateData data = trialSpawner.getStateData();
    TrialSpawnerConfig config = trialSpawner.activeConfig();
    ItemStack itemToDispense = data.getDispensingItems(level, config, trialSpawnerPos).getRandom(level.getRandom()).orElse(ItemStack.EMPTY);
    if (itemToDispense.isEmpty())
      return; 
    if (timeToSpawnItemSpawner(level, data))
      calculatePositionToSpawnSpawner(level, trialSpawnerPos, trialSpawner, data).ifPresent(pos -> {
            OminousItemSpawner itemSpawner = OminousItemSpawner.create(level, itemToDispense);
            itemSpawner.snapTo(pos);
            level.addFreshEntity(itemSpawner);
            float pitch = (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.2F + 1.0F;
            level.playSound(null, BlockPos.containing(pos), SoundEvents.TRIAL_SPAWNER_SPAWN_ITEM_BEGIN, SoundSource.BLOCKS, 1.0F, pitch);
            data.cooldownEndsAt = level.getGameTime() + trialSpawner.ominousConfig().ticksBetweenItemSpawners();
          }); 
  }
  
  private static Optional<Vec3> calculatePositionToSpawnSpawner(ServerLevel level, BlockPos trialSpawnerPos, TrialSpawner trialSpawner, TrialSpawnerStateData data) {
    Objects.requireNonNull(level);
    List<Player> nearbyPlayers = data.detectedPlayers.stream().map(level::getPlayerByUUID)
      .filter(Objects::nonNull)
      .filter(player -> (!player.isCreative() && 
        !player.isSpectator() && 
        player.isAlive() && 
        player.distanceToSqr(Vec3.atCenterOf(trialSpawnerPos)) <= (double)Mth.square(trialSpawner.getRequiredPlayerRange())))
      .toList();
    if (nearbyPlayers.isEmpty())
      return Optional.empty(); 
    Entity entity = selectEntityToSpawnItemAbove(nearbyPlayers, data.currentMobs, trialSpawner, trialSpawnerPos, level);
    if (entity == null)
      return Optional.empty(); 
    return calculatePositionAbove(entity, level);
  }
  
  private static Optional<Vec3> calculatePositionAbove(Entity entityToSpawnItemAbove, ServerLevel level) {
    Vec3 entityPos = entityToSpawnItemAbove.position();
    Vec3 trySpawnPos = entityPos.relative(Direction.UP, (double)(entityToSpawnItemAbove.getBbHeight() + 2.0F + (float)level.getRandom().nextInt(4)));
    BlockHitResult hitResult = level.clip(new ClipContext(entityPos, trySpawnPos, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty()));
    Vec3 down = Vec3.atCenterOf(hitResult.getBlockPos()).relative(Direction.DOWN, 1.0D);
    BlockPos blockPosDown = BlockPos.containing(down);
    if (!level.getBlockState(blockPosDown).getCollisionShape(level, blockPosDown).isEmpty())
      return Optional.empty(); 
    return Optional.of(down);
  }
  
  private static Entity selectEntityToSpawnItemAbove(List<Player> nearbyPlayers, Set<UUID> mobIds, TrialSpawner trialSpawner, BlockPos spawnerPos, ServerLevel level) {
    Objects.requireNonNull(level);
    Stream<Entity> nearbyMobs = mobIds.stream().map(level::getEntity)
      .filter(Objects::nonNull)
      .filter(target -> (target.isAlive() && target.distanceToSqr(Vec3.atCenterOf(spawnerPos)) <= (double)Mth.square(trialSpawner.getRequiredPlayerRange())));
    RandomSource random = level.getRandom();
    List<? extends Entity> eligibleEntities = random.nextBoolean() ? nearbyMobs.toList() : nearbyPlayers;
    if (eligibleEntities.isEmpty())
      return null; 
    if (eligibleEntities.size() == 1)
      return eligibleEntities.getFirst(); 
    return Util.getRandom(eligibleEntities, random);
  }
  
  private boolean timeToSpawnItemSpawner(ServerLevel serverLevel, TrialSpawnerStateData data) {
    return (serverLevel.getGameTime() >= data.cooldownEndsAt);
  }
  
  public int lightLevel() {
    return this.lightLevel;
  }
  
  public double spinningMobSpeed() {
    return this.spinningMobSpeed;
  }
  
  public boolean hasSpinningMob() {
    return (this.spinningMobSpeed >= 0.0D);
  }
  
  public boolean isCapableOfSpawning() {
    return this.isCapableOfSpawning;
  }
  
  public void emitParticles(Level level, BlockPos blockPos, boolean isOminous) {
    this.particleEmission.emit(level, level.getRandom(), blockPos, isOminous);
  }
  
  public String getSerializedName() {
    return this.name;
  }
  
  private static class LightLevel {
    private static final int UNLIT = 0;
    
    private static final int HALF_LIT = 4;
    
    private static final int LIT = 8;
  }
  
  private static class SpinningMob {
    private static final double NONE = -1.0D;
    
    private static final double SLOW = 200.0D;
    
    private static final double FAST = 1000.0D;
  }
  
  private static interface ParticleEmission {
    public static final ParticleEmission NONE = (level, random, pos, isOminous) -> {
      
      };
    
    public static final ParticleEmission SMALL_FLAMES = (level, random, pos, isOminous) -> {
        if (random.nextInt(2) == 0) {
          Vec3 vec = Vec3.atCenterOf(pos).offsetRandom(random, 0.9F);
          addParticle(isOminous ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SMALL_FLAME, vec, level);
        } 
      };
    
    public static final ParticleEmission FLAMES_AND_SMOKE = (level, random, pos, isOminous) -> {
        Vec3 vec = Vec3.atCenterOf(pos).offsetRandom(random, 1.0F);
        addParticle(ParticleTypes.SMOKE, vec, level);
        addParticle(isOminous ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, vec, level);
      };
    
    public static final ParticleEmission SMOKE_INSIDE_AND_TOP_FACE = (level, random, pos, isOminous) -> {
        Vec3 vec = Vec3.atCenterOf(pos).offsetRandom(random, 0.9F);
        if (random.nextInt(3) == 0)
          addParticle(ParticleTypes.SMOKE, vec, level); 
        if (level.getGameTime() % 20L == 0L) {
          Vec3 topFaceVec = Vec3.atCenterOf(pos).add(0.0D, 0.5D, 0.0D);
          int smokeCount = level.getRandom().nextInt(4) + 20;
          for (int i = 0; i < smokeCount; i++)
            addParticle(ParticleTypes.SMOKE, topFaceVec, level); 
        } 
      };
    
    void emit(Level param1Level, RandomSource param1RandomSource, BlockPos param1BlockPos, boolean param1Boolean);
    
    private static void addParticle(SimpleParticleType smoke, Vec3 vec, Level level) {
      level.addParticle(smoke, vec.x(), vec.y(), vec.z(), 0.0D, 0.0D, 0.0D);
    }
  }
}
