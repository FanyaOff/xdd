package net.minecraft.world.entity.decoration;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public abstract class BlockAttachedEntity extends Entity {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private int checkInterval;
  
  protected BlockPos pos;
  
  protected BlockAttachedEntity(EntityType<? extends BlockAttachedEntity> type, Level level) {
    super(type, level);
  }
  
  protected BlockAttachedEntity(EntityType<? extends BlockAttachedEntity> type, Level level, BlockPos pos) {
    this(type, level);
    this.pos = pos;
  }
  
  protected abstract void recalculateBoundingBox();
  
  public void tick() {
    Level level1 = level();
    ServerLevel level = (ServerLevel)level1;
    checkBelowWorld();
    if (level1 instanceof ServerLevel && this.checkInterval++ == 100) {
      this.checkInterval = 0;
      if (!isRemoved() && !survives()) {
        discard();
        dropItem(level, null);
      } 
    } 
  }
  
  public abstract boolean survives();
  
  public boolean isPickable() {
    return true;
  }
  
  public boolean skipAttackInteraction(Entity source) {
    if (source instanceof Player) {
      Player player = (Player)source;
      if (!level().mayInteract(player, this.pos))
        return true; 
      return hurtOrSimulate(damageSources().playerAttack(player), 0.0F);
    } 
    return false;
  }
  
  public boolean hurtClient(DamageSource source) {
    return !isInvulnerableToBase(source);
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    if (isInvulnerableToBase(source))
      return false; 
    if (!level.getGameRules().get(GameRules.MOB_GRIEFING) && source.getEntity() instanceof net.minecraft.world.entity.Mob)
      return false; 
    if (!isRemoved()) {
      kill(level);
      markHurt();
      dropItem(level, source.getEntity());
    } 
    return true;
  }
  
  public boolean ignoreExplosion(Explosion explosion) {
    Entity directEntity = explosion.getDirectSourceEntity();
    if (directEntity != null && directEntity.isInWater())
      return true; 
    if (explosion.shouldAffectBlocklikeEntities())
      return super.ignoreExplosion(explosion); 
    return true;
  }
  
  public void move(MoverType moverType, Vec3 delta) {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (!isRemoved() && delta.lengthSqr() > 0.0D) {
        kill(serverLevel);
        dropItem(serverLevel, null);
      } 
    } 
  }
  
  public void push(double xa, double ya, double za) {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (!isRemoved() && xa * xa + ya * ya + za * za > 0.0D) {
        kill(serverLevel);
        dropItem(serverLevel, null);
      } 
    } 
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    output.store("block_pos", BlockPos.CODEC, getPos());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    BlockPos storedPos = input.<BlockPos>read("block_pos", BlockPos.CODEC).orElse(null);
    if (storedPos == null || !storedPos.closerThan(blockPosition(), 16.0D)) {
      LOGGER.error("Block-attached entity at invalid position: {}", storedPos);
      return;
    } 
    this.pos = storedPos;
  }
  
  public abstract void dropItem(ServerLevel paramServerLevel, Entity paramEntity);
  
  protected boolean repositionEntityAfterLoad() {
    return false;
  }
  
  public void setPos(double x, double y, double z) {
    this.pos = BlockPos.containing(x, y, z);
    recalculateBoundingBox();
    this.needsSync = true;
  }
  
  public BlockPos getPos() {
    return this.pos;
  }
  
  public void thunderHit(ServerLevel level, LightningBolt lightningBolt) {}
  
  public void refreshDimensions() {}
}
