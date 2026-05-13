package net.minecraft.world.entity;

import com.google.common.collect.Sets;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class LightningBolt extends Entity {
  private final Set<Entity> hitEntities = Sets.newHashSet();
  
  public LightningBolt(EntityType<? extends LightningBolt> type, Level level) {
    super(type, level);
  }
  
  private int life = 2;
  
  public long seed = this.random.nextLong();
  
  private int flashes = this.random.nextInt(3) + 1;
  
  private static final int START_LIFE = 2;
  
  private static final double DAMAGE_RADIUS = 3.0D;
  
  private static final double DETECTION_RADIUS = 15.0D;
  
  private boolean visualOnly;
  
  private ServerPlayer cause;
  
  private int blocksSetOnFire;
  
  public void setVisualOnly(boolean visualOnly) {
    this.visualOnly = visualOnly;
  }
  
  public SoundSource getSoundSource() {
    return SoundSource.WEATHER;
  }
  
  public ServerPlayer getCause() {
    return this.cause;
  }
  
  public void setCause(ServerPlayer cause) {
    this.cause = cause;
  }
  
  private void powerLightningRod() {
    BlockPos strikePosition = getStrikePosition();
    BlockState stateBelow = level().getBlockState(strikePosition);
    Block block = stateBelow.getBlock();
    if (block instanceof LightningRodBlock) {
      LightningRodBlock lightningRodBlock = (LightningRodBlock)block;
      lightningRodBlock.onLightningStrike(stateBelow, level(), strikePosition);
    } 
  }
  
  public void tick() {
    super.tick();
    if (this.life == 2)
      if (level().isClientSide()) {
        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 10000.0F, 0.8F + this.random.nextFloat() * 0.2F, false);
        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.WEATHER, 2.0F, 0.5F + this.random.nextFloat() * 0.2F, false);
      } else {
        Difficulty difficulty = level().getDifficulty();
        if (difficulty == Difficulty.NORMAL || difficulty == Difficulty.HARD)
          spawnFire(4); 
        powerLightningRod();
        clearCopperOnLightningStrike(level(), getStrikePosition());
        gameEvent(GameEvent.LIGHTNING_STRIKE);
      }  
    this.life--;
    if (this.life < 0)
      if (this.flashes == 0) {
        if (level() instanceof ServerLevel) {
          List<Entity> viewers = level().getEntities(this, new AABB(getX() - 15.0D, getY() - 15.0D, getZ() - 15.0D, getX() + 15.0D, getY() + 6.0D + 15.0D, getZ() + 15.0D), entity -> 
              (entity.isAlive() && !this.hitEntities.contains(entity)));
          for (ServerPlayer player : ((ServerLevel)level()).getPlayers(player -> (player.distanceTo(this) < 256.0F)))
            CriteriaTriggers.LIGHTNING_STRIKE.trigger(player, this, viewers); 
        } 
        discard();
      } else if (this.life < -this.random.nextInt(10)) {
        this.flashes--;
        this.life = 1;
        this.seed = this.random.nextLong();
        spawnFire(0);
      }  
    if (this.life >= 0)
      if (!(level() instanceof ServerLevel)) {
        level().setSkyFlashTime(2);
      } else if (!this.visualOnly) {
        List<Entity> entities = level().getEntities(this, new AABB(getX() - 3.0D, getY() - 3.0D, getZ() - 3.0D, getX() + 3.0D, getY() + 6.0D + 3.0D, getZ() + 3.0D), Entity::isAlive);
        for (Entity entity : entities)
          entity.thunderHit((ServerLevel)level(), this); 
        this.hitEntities.addAll(entities);
        if (this.cause != null)
          CriteriaTriggers.CHANNELED_LIGHTNING.trigger(this.cause, entities); 
      }  
  }
  
  private BlockPos getStrikePosition() {
    Vec3 position = position();
    return BlockPos.containing(position.x, position.y - 1.0E-6D, position.z);
  }
  
  private void spawnFire(int additionalSources) {
    ServerLevel level;
    if (!this.visualOnly) {
      Level level1 = level();
      if (level1 instanceof ServerLevel) {
        level = (ServerLevel)level1;
      } else {
        return;
      } 
    } else {
      return;
    } 
    BlockPos pos = blockPosition();
    if (!level.canSpreadFireAround(pos))
      return; 
    BlockState fire = BaseFireBlock.getState(level, pos);
    if (level.getBlockState(pos).isAir() && fire.canSurvive(level, pos)) {
      level.setBlockAndUpdate(pos, fire);
      this.blocksSetOnFire++;
    } 
    for (int i = 0; i < additionalSources; i++) {
      BlockPos nearbyPos = pos.offset(this.random.nextInt(3) - 1, this.random.nextInt(3) - 1, this.random.nextInt(3) - 1);
      fire = BaseFireBlock.getState(level, nearbyPos);
      if (level.getBlockState(nearbyPos).isAir() && fire.canSurvive(level, nearbyPos)) {
        level.setBlockAndUpdate(nearbyPos, fire);
        this.blocksSetOnFire++;
      } 
    } 
  }
  
  private static void clearCopperOnLightningStrike(Level level, BlockPos struckPos) {
    BlockState struckState = level.getBlockState(struckPos);
    boolean isWaxed = (HoneycombItem.WAX_OFF_BY_BLOCK.get().get(struckState.getBlock()) != null);
    boolean isWeatheringCopper = struckState.getBlock() instanceof WeatheringCopper;
    if (!isWeatheringCopper && !isWaxed)
      return; 
    if (isWeatheringCopper)
      level.setBlockAndUpdate(struckPos, WeatheringCopper.getFirst(level.getBlockState(struckPos))); 
    BlockPos.MutableBlockPos workPos = struckPos.mutable();
    RandomSource random = level.getRandom();
    int strikesCount = random.nextInt(3) + 3;
    for (int strike = 0; strike < strikesCount; strike++) {
      int stepCount = random.nextInt(8) + 1;
      randomWalkCleaningCopper(level, struckPos, workPos, stepCount);
    } 
  }
  
  private static void randomWalkCleaningCopper(Level level, BlockPos originalStrikePos, BlockPos.MutableBlockPos workPos, int stepCount) {
    workPos.set(originalStrikePos);
    for (int step = 0; step < stepCount; step++) {
      Optional<BlockPos> stepPos = randomStepCleaningCopper(level, workPos);
      if (stepPos.isEmpty())
        break; 
      workPos.set(stepPos.get());
    } 
  }
  
  private static Optional<BlockPos> randomStepCleaningCopper(Level level, BlockPos pos) {
    for (BlockPos candidate : BlockPos.randomInCube(level.getRandom(), 10, pos, 1)) {
      BlockState state = level.getBlockState(candidate);
      if (state.getBlock() instanceof WeatheringCopper) {
        WeatheringCopper.getPrevious(state).ifPresent(s -> level.setBlockAndUpdate(candidate, s));
        level.levelEvent(3002, candidate, -1);
        return Optional.of(candidate);
      } 
    } 
    return Optional.empty();
  }
  
  public boolean shouldRenderAtSqrDistance(double distance) {
    double size = 64.0D * getViewScale();
    return (distance < size * size);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {}
  
  protected void readAdditionalSaveData(ValueInput input) {}
  
  protected void addAdditionalSaveData(ValueOutput output) {}
  
  public int getBlocksSetOnFire() {
    return this.blocksSetOnFire;
  }
  
  public Stream<Entity> getHitEntities() {
    return this.hitEntities.stream().filter(Entity::isAlive);
  }
  
  public final boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    return false;
  }
}
