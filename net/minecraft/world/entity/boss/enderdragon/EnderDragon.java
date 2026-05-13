package net.minecraft.world.entity.boss.enderdragon;

import com.google.common.collect.Lists;
import com.mojang.logging.LogUtils;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhaseManager;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import net.minecraft.world.level.pathfinder.BinaryHeap;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public class EnderDragon extends Mob implements Enemy {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static final EntityDataAccessor<Integer> DATA_PHASE = SynchedEntityData.defineId(EnderDragon.class, EntityDataSerializers.INT);
  
  private static final TargetingConditions CRYSTAL_DESTROY_TARGETING = TargetingConditions.forCombat().range(64.0D);
  
  private static final int GROWL_INTERVAL_MIN = 200;
  
  private static final int GROWL_INTERVAL_MAX = 400;
  
  private static final float SITTING_ALLOWED_DAMAGE_PERCENTAGE = 0.25F;
  
  private static final String DRAGON_DEATH_TIME_KEY = "DragonDeathTime";
  
  private static final String DRAGON_PHASE_KEY = "DragonPhase";
  
  private static final int DEFAULT_DEATH_TIME = 0;
  
  public final DragonFlightHistory flightHistory = new DragonFlightHistory();
  
  private final EnderDragonPart[] subEntities;
  
  public final EnderDragonPart head;
  
  private final EnderDragonPart neck;
  
  private final EnderDragonPart body;
  
  private final EnderDragonPart tail1;
  
  private final EnderDragonPart tail2;
  
  private final EnderDragonPart tail3;
  
  private final EnderDragonPart wing1;
  
  private final EnderDragonPart wing2;
  
  public float oFlapTime;
  
  public float flapTime;
  
  public boolean inWall;
  
  public int dragonDeathTime = 0;
  
  public float yRotA;
  
  public EndCrystal nearestCrystal;
  
  private EnderDragonFight dragonFight;
  
  private BlockPos fightOrigin = BlockPos.ZERO;
  
  private final EnderDragonPhaseManager phaseManager;
  
  private int growlTime = 100;
  
  private float sittingDamageReceived;
  
  private final Node[] nodes = new Node[24];
  
  private final int[] nodeAdjacency = new int[24];
  
  private final BinaryHeap openSet = new BinaryHeap();
  
  public EnderDragon(EntityType<? extends EnderDragon> type, Level level) {
    super(EntityTypes.ENDER_DRAGON, level);
    this.head = new EnderDragonPart(this, "head", 1.0F, 1.0F);
    this.neck = new EnderDragonPart(this, "neck", 3.0F, 3.0F);
    this.body = new EnderDragonPart(this, "body", 5.0F, 3.0F);
    this.tail1 = new EnderDragonPart(this, "tail", 2.0F, 2.0F);
    this.tail2 = new EnderDragonPart(this, "tail", 2.0F, 2.0F);
    this.tail3 = new EnderDragonPart(this, "tail", 2.0F, 2.0F);
    this.wing1 = new EnderDragonPart(this, "wing", 4.0F, 2.0F);
    this.wing2 = new EnderDragonPart(this, "wing", 4.0F, 2.0F);
    this.subEntities = new EnderDragonPart[] { this.head, this.neck, this.body, this.tail1, this.tail2, this.tail3, this.wing1, this.wing2 };
    setHealth(getMaxHealth());
    this.noPhysics = true;
    this.phaseManager = new EnderDragonPhaseManager(this);
  }
  
  public void setDragonFight(EnderDragonFight fight) {
    this.dragonFight = fight;
  }
  
  public void setFightOrigin(BlockPos fightOrigin) {
    this.fightOrigin = fightOrigin;
  }
  
  public BlockPos getFightOrigin() {
    return this.fightOrigin;
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Mob.createMobAttributes()
      .add(Attributes.MAX_HEALTH, 200.0D)
      .add(Attributes.CAMERA_DISTANCE, 16.0D);
  }
  
  public boolean isFlapping() {
    float flap = Mth.cos((double)(this.flapTime * 6.2831855F));
    float oldFlap = Mth.cos((double)(this.oFlapTime * 6.2831855F));
    return (oldFlap <= -0.3F && flap >= -0.3F);
  }
  
  public void onFlap() {
    if (level().isClientSide() && !isSilent())
      level().playLocalSound(getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_FLAP, getSoundSource(), 5.0F, 0.8F + this.random.nextFloat() * 0.3F, false); 
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_PHASE, Integer.valueOf(EnderDragonPhase.HOVERING.getId()));
  }
  
  public void aiStep() {
    ServerLevel level;
    processFlappingMovement();
    if (level().isClientSide()) {
      setHealth(getHealth());
      if (!isSilent() && 
        !this.phaseManager.getCurrentPhase().isSitting() && --this.growlTime < 0) {
        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, getSoundSource(), 2.5F, 0.8F + this.random.nextFloat() * 0.3F, false);
        this.growlTime = 200 + this.random.nextInt(200);
      } 
    } 
    if (this.dragonFight == null) {
      Level level2 = level();
      if (level2 instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level2;
        EnderDragonFight maybeOurFight = serverLevel.getDragonFight();
        if (maybeOurFight != null && getUUID().equals(maybeOurFight.dragonUUID()))
          this.dragonFight = maybeOurFight; 
      } 
    } 
    this.oFlapTime = this.flapTime;
    if (isDeadOrDying()) {
      float xo = (this.random.nextFloat() - 0.5F) * 8.0F;
      float yo = (this.random.nextFloat() - 0.5F) * 4.0F;
      float zo = (this.random.nextFloat() - 0.5F) * 8.0F;
      level().addParticle(ParticleTypes.EXPLOSION, getX() + (double)xo, getY() + 2.0D + (double)yo, getZ() + (double)zo, 0.0D, 0.0D, 0.0D);
      return;
    } 
    checkCrystals();
    Vec3 movement = getDeltaMovement();
    float flapSpeed = 0.2F / ((float)movement.horizontalDistance() * 10.0F + 1.0F);
    flapSpeed *= (float)Math.pow(2.0D, movement.y);
    if (this.phaseManager.getCurrentPhase().isSitting()) {
      this.flapTime += 0.1F;
    } else if (this.inWall) {
      this.flapTime += flapSpeed * 0.5F;
    } else {
      this.flapTime += flapSpeed;
    } 
    setYRot(Mth.wrapDegrees(getYRot()));
    if (isNoAi()) {
      this.flapTime = 0.5F;
      return;
    } 
    this.flightHistory.record(getY(), getYRot());
    Level level1 = level();
    if (level1 instanceof ServerLevel) {
      level = (ServerLevel)level1;
    } else {
      this.interpolation.interpolate();
      this.phaseManager.getCurrentPhase().doClientTick();
      if (!level().isClientSide())
        applyEffectsFromBlocks(); 
    } 
    DragonPhaseInstance currentPhase = this.phaseManager.getCurrentPhase();
    currentPhase.doServerTick(level);
    if (this.phaseManager.getCurrentPhase() != currentPhase) {
      currentPhase = this.phaseManager.getCurrentPhase();
      currentPhase.doServerTick(level);
    } 
    Vec3 targetLocation = currentPhase.getFlyTargetLocation();
    if (targetLocation != null) {
      double xdd = targetLocation.x - getX();
      double ydd = targetLocation.y - getY();
      double zdd = targetLocation.z - getZ();
      double distToTarget = xdd * xdd + ydd * ydd + zdd * zdd;
      float max = currentPhase.getFlySpeed();
      double horizontalDist = Math.sqrt(xdd * xdd + zdd * zdd);
      if (horizontalDist > 0.0D)
        ydd = Mth.clamp(ydd / horizontalDist, (double)-max, (double)max); 
      setDeltaMovement(getDeltaMovement().add(0.0D, ydd * 0.01D, 0.0D));
      setYRot(Mth.wrapDegrees(getYRot()));
      Vec3 aim = targetLocation.subtract(getX(), getY(), getZ()).normalize();
      Vec3 dir = new Vec3((double)Mth.sin((double)(getYRot() * 0.017453292F)), (getDeltaMovement()).y, (double)-Mth.cos((double)(getYRot() * 0.017453292F))).normalize();
      float dot = Math.max(((float)dir.dot(aim) + 0.5F) / 1.5F, 0.0F);
      if (Math.abs(xdd) > 9.999999747378752E-6D || Math.abs(zdd) > 9.999999747378752E-6D) {
        float yRotD = Mth.clamp(Mth.wrapDegrees(180.0F - (float)Mth.atan2(xdd, zdd) * 57.295776F - getYRot()), -50.0F, 50.0F);
        this.yRotA *= 0.8F;
        this.yRotA += yRotD * currentPhase.getTurnSpeed();
        setYRot(getYRot() + this.yRotA * 0.1F);
      } 
      float span = (float)(2.0D / (distToTarget + 1.0D));
      float speed = 0.06F;
      moveRelative(0.06F * (dot * span + 1.0F - span), new Vec3(0.0D, 0.0D, -1.0D));
      if (this.inWall) {
        move(MoverType.SELF, getDeltaMovement().scale(0.800000011920929D));
      } else {
        move(MoverType.SELF, getDeltaMovement());
      } 
      Vec3 actual = getDeltaMovement().normalize();
      double slide = 0.8D + 0.15D * (actual.dot(dir) + 1.0D) / 2.0D;
      setDeltaMovement(getDeltaMovement().multiply(slide, 0.9100000262260437D, slide));
    } 
    if (!level().isClientSide());
  }
  
  private void tickPart(EnderDragonPart part, double x, double y, double z) {
    part.setPos(getX() + x, getY() + y, getZ() + z);
  }
  
  private float getHeadYOffset() {
    if (this.phaseManager.getCurrentPhase().isSitting())
      return -1.0F; 
    DragonFlightHistory.Sample p0 = this.flightHistory.get(5);
    DragonFlightHistory.Sample p1 = this.flightHistory.get(0);
    return (float)(p0.y() - p1.y());
  }
  
  private void checkCrystals() {
    if (this.nearestCrystal != null)
      if (this.nearestCrystal.isRemoved()) {
        this.nearestCrystal = null;
      } else if (this.tickCount % 10 == 0 && 
        getHealth() < getMaxHealth()) {
        setHealth(getHealth() + 1.0F);
      }  
    if (this.random.nextInt(10) == 0) {
      List<EndCrystal> crystals = level().getEntitiesOfClass(EndCrystal.class, getBoundingBox().inflate(32.0D));
      EndCrystal nearest = null;
      double distance = Double.MAX_VALUE;
      for (EndCrystal crystal : crystals) {
        double dist = crystal.distanceToSqr(this);
        if (dist < distance) {
          distance = dist;
          nearest = crystal;
        } 
      } 
      this.nearestCrystal = nearest;
    } 
  }
  
  private void knockBack(ServerLevel serverLevel, List<Entity> entities) {
    double xm = ((this.body.getBoundingBox()).minX + (this.body.getBoundingBox()).maxX) / 2.0D;
    double zm = ((this.body.getBoundingBox()).minZ + (this.body.getBoundingBox()).maxZ) / 2.0D;
    for (Entity entity : entities) {
      if (entity instanceof LivingEntity) {
        LivingEntity livingTarget = (LivingEntity)entity;
        double xd = entity.getX() - xm;
        double zd = entity.getZ() - zm;
        double dd = Math.max(xd * xd + zd * zd, 0.1D);
        entity.push(xd / dd * 4.0D, 0.20000000298023224D, zd / dd * 4.0D);
        if (!this.phaseManager.getCurrentPhase().isSitting() && livingTarget.getLastHurtByMobTimestamp() < entity.tickCount - 2) {
          DamageSource damageSource = damageSources().mobAttack(this);
          entity.hurtServer(serverLevel, damageSource, 5.0F);
          EnchantmentHelper.doPostAttackEffects(serverLevel, entity, damageSource);
        } 
      } 
    } 
  }
  
  private void hurt(ServerLevel level, List<Entity> entities) {
    for (Entity target : entities) {
      if (target instanceof LivingEntity) {
        DamageSource damageSource = damageSources().mobAttack(this);
        target.hurtServer(level, damageSource, 10.0F);
        EnchantmentHelper.doPostAttackEffects(level, target, damageSource);
      } 
    } 
  }
  
  private float rotWrap(double d) {
    return (float)Mth.wrapDegrees(d);
  }
  
  private boolean checkWalls(ServerLevel level, AABB bb) {
    int x0 = Mth.floor(bb.minX);
    int y0 = Mth.floor(bb.minY);
    int z0 = Mth.floor(bb.minZ);
    int x1 = Mth.floor(bb.maxX);
    int y1 = Mth.floor(bb.maxY);
    int z1 = Mth.floor(bb.maxZ);
    boolean hitWall = false;
    boolean destroyedBlock = false;
    for (int x = x0; x <= x1; x++) {
      for (int y = y0; y <= y1; y++) {
        for (int z = z0; z <= z1; z++) {
          BlockPos blockPos = new BlockPos(x, y, z);
          BlockState state = level.getBlockState(blockPos);
          if (!state.isAir() && !state.is(BlockTags.DRAGON_TRANSPARENT))
            if (!level.getGameRules().get(GameRules.MOB_GRIEFING) || state.is(BlockTags.DRAGON_IMMUNE)) {
              hitWall = true;
            } else {
              destroyedBlock = (level.removeBlock(blockPos, false) || destroyedBlock);
            }  
        } 
      } 
    } 
    if (destroyedBlock) {
      BlockPos randomPos = new BlockPos(x0 + 
          this.random.nextInt(x1 - x0 + 1), y0 + 
          this.random.nextInt(y1 - y0 + 1), z0 + 
          this.random.nextInt(z1 - z0 + 1));
      level.levelEvent(2008, randomPos, 0);
    } 
    return hitWall;
  }
  
  public boolean hurt(ServerLevel level, EnderDragonPart part, DamageSource source, float damage) {
    if (this.phaseManager.getCurrentPhase().getPhase() == EnderDragonPhase.DYING)
      return false; 
    damage = this.phaseManager.getCurrentPhase().onHurt(source, damage);
    if (part != this.head)
      damage = damage / 4.0F + Math.min(damage, 1.0F); 
    if (damage < 0.01F)
      return false; 
    if (source.getEntity() instanceof Player || source.is(DamageTypeTags.ALWAYS_HURTS_ENDER_DRAGONS)) {
      float healthBefore = getHealth();
      reallyHurt(level, source, damage);
      if (this.phaseManager.getCurrentPhase().isSitting()) {
        this.sittingDamageReceived = this.sittingDamageReceived + healthBefore - getHealth();
        if (this.sittingDamageReceived > 0.25F * getMaxHealth()) {
          this.sittingDamageReceived = 0.0F;
          this.phaseManager.setPhase(EnderDragonPhase.TAKEOFF);
        } 
      } 
    } 
    return true;
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    return hurt(level, this.body, source, damage);
  }
  
  protected void reallyHurt(ServerLevel level, DamageSource source, float damage) {
    super.hurtServer(level, source, damage);
  }
  
  protected void handleKillingBlow() {
    if (!this.phaseManager.getCurrentPhase().isSitting()) {
      setHealth(1.0F);
      this.phaseManager.setPhase(EnderDragonPhase.DYING);
    } 
  }
  
  public void knockback(double power, double xd, double zd, DamageSource source, float damage) {
    if (this.phaseManager.getCurrentPhase().isSitting())
      return; 
    super.knockback(power, xd, zd, source, damage);
  }
  
  public void kill(ServerLevel level) {
    remove(Entity.RemovalReason.KILLED);
    gameEvent(GameEvent.ENTITY_DIE);
    if (this.dragonFight != null) {
      this.dragonFight.updateDragon(this);
      this.dragonFight.setDragonKilled(this);
    } 
  }
  
  protected void tickDeath() {
    if (this.dragonFight != null)
      this.dragonFight.updateDragon(this); 
    this.dragonDeathTime++;
    if (this.dragonDeathTime >= 180 && this.dragonDeathTime <= 200) {
      float xo = (this.random.nextFloat() - 0.5F) * 8.0F;
      float yo = (this.random.nextFloat() - 0.5F) * 4.0F;
      float zo = (this.random.nextFloat() - 0.5F) * 8.0F;
      level().addParticle(ParticleTypes.EXPLOSION_EMITTER, getX() + (double)xo, getY() + 2.0D + (double)yo, getZ() + (double)zo, 0.0D, 0.0D, 0.0D);
    } 
    int xpCount = 500;
    if (this.dragonFight != null && !this.dragonFight.hasPreviouslyKilledDragon())
      xpCount = 12000; 
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (this.dragonDeathTime > 150 && this.dragonDeathTime % 5 == 0 && serverLevel.getGameRules().get(GameRules.MOB_DROPS))
        ExperienceOrb.award(serverLevel, position(), Mth.floor((float)xpCount * 0.08F)); 
      if (this.dragonDeathTime == 1 && !isSilent())
        serverLevel.globalLevelEvent(1028, blockPosition(), 0); 
    } 
    Vec3 deathMove = new Vec3(0.0D, 0.10000000149011612D, 0.0D);
    move(MoverType.SELF, deathMove);
    for (EnderDragonPart dragonPart : this.subEntities) {
      dragonPart.setOldPosAndRot();
      dragonPart.setPos(dragonPart.position().add(deathMove));
    } 
    if (this.dragonDeathTime >= 200) {
      Level level1 = level();
      if (level1 instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level1;
        if (serverLevel.getGameRules().get(GameRules.MOB_DROPS))
          ExperienceOrb.award(serverLevel, position(), Mth.floor((float)xpCount * 0.2F)); 
        if (this.dragonFight != null)
          this.dragonFight.setDragonKilled(this); 
        remove(Entity.RemovalReason.KILLED);
        gameEvent(GameEvent.ENTITY_DIE);
      } 
    } 
  }
  
  public int findClosestNode() {
    if (this.nodes[0] == null) {
      for (int i = 0; i < 24; i++) {
        int nodeX, nodeZ;
        int yAdjustment = 5;
        int multiplier = i;
        if (i < 12) {
          nodeX = Mth.floor(60.0F * Mth.cos((double)(2.0F * (-3.1415927F + 0.2617994F * (float)multiplier))));
          nodeZ = Mth.floor(60.0F * Mth.sin((double)(2.0F * (-3.1415927F + 0.2617994F * (float)multiplier))));
        } else if (i < 20) {
          multiplier -= 12;
          nodeX = Mth.floor(40.0F * Mth.cos((double)(2.0F * (-3.1415927F + 0.3926991F * (float)multiplier))));
          nodeZ = Mth.floor(40.0F * Mth.sin((double)(2.0F * (-3.1415927F + 0.3926991F * (float)multiplier))));
          yAdjustment += 10;
        } else {
          multiplier -= 20;
          nodeX = Mth.floor(20.0F * Mth.cos((double)(2.0F * (-3.1415927F + 0.7853982F * (float)multiplier))));
          nodeZ = Mth.floor(20.0F * Mth.sin((double)(2.0F * (-3.1415927F + 0.7853982F * (float)multiplier))));
        } 
        int nodeY = Math.max(73, level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(nodeX, 0, nodeZ)).getY() + yAdjustment);
        this.nodes[i] = new Node(nodeX, nodeY, nodeZ);
      } 
      this.nodeAdjacency[0] = 6146;
      this.nodeAdjacency[1] = 8197;
      this.nodeAdjacency[2] = 8202;
      this.nodeAdjacency[3] = 16404;
      this.nodeAdjacency[4] = 32808;
      this.nodeAdjacency[5] = 32848;
      this.nodeAdjacency[6] = 65696;
      this.nodeAdjacency[7] = 131392;
      this.nodeAdjacency[8] = 131712;
      this.nodeAdjacency[9] = 263424;
      this.nodeAdjacency[10] = 526848;
      this.nodeAdjacency[11] = 525313;
      this.nodeAdjacency[12] = 1581057;
      this.nodeAdjacency[13] = 3166214;
      this.nodeAdjacency[14] = 2138120;
      this.nodeAdjacency[15] = 6373424;
      this.nodeAdjacency[16] = 4358208;
      this.nodeAdjacency[17] = 12910976;
      this.nodeAdjacency[18] = 9044480;
      this.nodeAdjacency[19] = 9706496;
      this.nodeAdjacency[20] = 15216640;
      this.nodeAdjacency[21] = 13688832;
      this.nodeAdjacency[22] = 11763712;
      this.nodeAdjacency[23] = 8257536;
    } 
    return findClosestNode(getX(), getY(), getZ());
  }
  
  public int findClosestNode(double tX, double tY, double tZ) {
    float closestDist = 10000.0F;
    int closestIndex = 0;
    Node currentPos = new Node(Mth.floor(tX), Mth.floor(tY), Mth.floor(tZ));
    int startIndex = 0;
    if (this.dragonFight == null || this.dragonFight.aliveCrystals() == 0)
      startIndex = 12; 
    for (int i = startIndex; i < 24; i++) {
      if (this.nodes[i] != null) {
        float dist = this.nodes[i].distanceToSqr(currentPos);
        if (dist < closestDist) {
          closestDist = dist;
          closestIndex = i;
        } 
      } 
    } 
    return closestIndex;
  }
  
  public Path findPath(int startIndex, int endIndex, Node finalNode) {
    for (int i = 0; i < 24; i++) {
      Node node = this.nodes[i];
      node.closed = false;
      node.f = 0.0F;
      node.g = 0.0F;
      node.h = 0.0F;
      node.cameFrom = null;
      node.heapIdx = -1;
    } 
    Node from = this.nodes[startIndex];
    Node to = this.nodes[endIndex];
    from.g = 0.0F;
    from.h = from.distanceTo(to);
    from.f = from.h;
    this.openSet.clear();
    this.openSet.insert(from);
    Node closest = from;
    int minimumNodeIndex = 0;
    if (this.dragonFight == null || this.dragonFight.aliveCrystals() == 0)
      minimumNodeIndex = 12; 
    while (!this.openSet.isEmpty()) {
      Node openNode = this.openSet.pop();
      if (openNode.equals(to)) {
        if (finalNode != null) {
          finalNode.cameFrom = to;
          to = finalNode;
        } 
        return reconstructPath(from, to);
      } 
      if (openNode.distanceTo(to) < closest.distanceTo(to))
        closest = openNode; 
      openNode.closed = true;
      int xIndex = 0;
      for (int k = 0; k < 24; k++) {
        if (this.nodes[k] == openNode) {
          xIndex = k;
          break;
        } 
      } 
      for (int j = minimumNodeIndex; j < 24; j++) {
        if ((this.nodeAdjacency[xIndex] & 1 << j) > 0) {
          Node adjacentNode = this.nodes[j];
          if (!adjacentNode.closed) {
            float tentativeGScore = openNode.g + openNode.distanceTo(adjacentNode);
            if (!adjacentNode.inOpenSet() || tentativeGScore < adjacentNode.g) {
              adjacentNode.cameFrom = openNode;
              adjacentNode.g = tentativeGScore;
              adjacentNode.h = adjacentNode.distanceTo(to);
              if (adjacentNode.inOpenSet()) {
                this.openSet.changeCost(adjacentNode, adjacentNode.g + adjacentNode.h);
              } else {
                adjacentNode.f = adjacentNode.g + adjacentNode.h;
                this.openSet.insert(adjacentNode);
              } 
            } 
          } 
        } 
      } 
    } 
    if (closest == from)
      return null; 
    LOGGER.debug("Failed to find path from {} to {}", Integer.valueOf(startIndex), Integer.valueOf(endIndex));
    if (finalNode != null) {
      finalNode.cameFrom = closest;
      closest = finalNode;
    } 
    return reconstructPath(from, closest);
  }
  
  private Path reconstructPath(Node from, Node to) {
    List<Node> nodes = Lists.newArrayList();
    Node node = to;
    nodes.add(0, node);
    while (node.cameFrom != null) {
      node = node.cameFrom;
      nodes.add(0, node);
    } 
    return new Path(nodes, new BlockPos(to.x, to.y, to.z), true);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putInt("DragonPhase", this.phaseManager.getCurrentPhase().getPhase().getId());
    output.putInt("DragonDeathTime", this.dragonDeathTime);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    input.getInt("DragonPhase").ifPresent(phaseId -> 
        this.phaseManager.setPhase(EnderDragonPhase.getById(phaseId.intValue())));
    this.dragonDeathTime = input.getIntOr("DragonDeathTime", 0);
  }
  
  public void checkDespawn() {}
  
  public EnderDragonPart[] getSubEntities() {
    return this.subEntities;
  }
  
  public boolean isPickable() {
    return false;
  }
  
  public SoundSource getSoundSource() {
    return SoundSource.HOSTILE;
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.ENDER_DRAGON_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.ENDER_DRAGON_HURT;
  }
  
  protected float getSoundVolume() {
    return 5.0F;
  }
  
  public Vec3 getHeadLookVector(float a) {
    Vec3 result;
    DragonPhaseInstance phaseInstance = this.phaseManager.getCurrentPhase();
    EnderDragonPhase<? extends DragonPhaseInstance> phase = phaseInstance.getPhase();
    if (phase == EnderDragonPhase.LANDING || phase == EnderDragonPhase.TAKEOFF) {
      BlockPos egg = level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EndPodiumFeature.getLocation(this.fightOrigin));
      float dist = Math.max((float)Math.sqrt(egg.distToCenterSqr(position())) / 4.0F, 1.0F);
      float yOffset = 6.0F / dist;
      float xRotOld = getXRot();
      float rotScale = 1.5F;
      setXRot(-yOffset * 1.5F * 5.0F);
      result = getViewVector(a);
      setXRot(xRotOld);
    } else if (phaseInstance.isSitting()) {
      float xRotOld = getXRot();
      float rotScale = 1.5F;
      setXRot(-45.0F);
      result = getViewVector(a);
      setXRot(xRotOld);
    } else {
      result = getViewVector(a);
    } 
    return result;
  }
  
  public void onCrystalDestroyed(ServerLevel level, EndCrystal crystal, BlockPos pos, DamageSource source) {
    Player player;
    Entity entity = source.getEntity();
    if (entity instanceof Player) {
      Player playerSource = (Player)entity;
      player = playerSource;
    } else {
      player = level.getNearestPlayer(CRYSTAL_DESTROY_TARGETING, (double)pos.getX(), (double)pos.getY(), (double)pos.getZ());
    } 
    if (crystal == this.nearestCrystal)
      hurt(level, this.head, damageSources().explosion(crystal, player), 10.0F); 
    this.phaseManager.getCurrentPhase().onCrystalDestroyed(crystal, pos, source, player);
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (DATA_PHASE.equals(accessor) && level().isClientSide())
      this.phaseManager.setPhase(EnderDragonPhase.getById(getEntityData().get(DATA_PHASE).intValue())); 
    super.onSyncedDataUpdated(accessor);
  }
  
  public EnderDragonPhaseManager getPhaseManager() {
    return this.phaseManager;
  }
  
  public EnderDragonFight getDragonFight() {
    return this.dragonFight;
  }
  
  public boolean addEffect(MobEffectInstance newEffect, Entity source) {
    return false;
  }
  
  protected boolean canRide(Entity vehicle) {
    return false;
  }
  
  public boolean canUsePortal(boolean ignorePassenger) {
    return false;
  }
  
  public void recreateFromPacket(ClientboundAddEntityPacket packet) {
    super.recreateFromPacket(packet);
    EnderDragonPart[] subEntities = getSubEntities();
    for (int i = 0; i < subEntities.length; i++)
      subEntities[i].setId(i + packet.getId() + 1); 
  }
  
  public boolean canAttack(LivingEntity target) {
    return target.canBeSeenAsEnemy();
  }
  
  protected float sanitizeScale(float scale) {
    return 1.0F;
  }
}
