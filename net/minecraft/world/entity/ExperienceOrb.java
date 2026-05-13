package net.minecraft.world.entity;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ExperienceOrb extends Entity {
  protected static final EntityDataAccessor<Integer> DATA_VALUE = SynchedEntityData.defineId(ExperienceOrb.class, EntityDataSerializers.INT);
  
  private static final int LIFETIME = 6000;
  
  private static final int ENTITY_SCAN_PERIOD = 20;
  
  private static final int MAX_FOLLOW_DIST = 8;
  
  private static final int ORB_GROUPS_PER_AREA = 40;
  
  private static final double ORB_MERGE_DISTANCE = 0.5D;
  
  private static final short DEFAULT_HEALTH = 5;
  
  private static final short DEFAULT_AGE = 0;
  
  private static final short DEFAULT_VALUE = 0;
  
  private static final int DEFAULT_COUNT = 1;
  
  private int age = 0;
  
  private int health = 5;
  
  private int count = 1;
  
  private Player followingPlayer;
  
  private final InterpolationHandler interpolation = new InterpolationHandler(this);
  
  public ExperienceOrb(Level level, double x, double y, double z, int value) {
    this(level, new Vec3(x, y, z), Vec3.ZERO, value);
  }
  
  public ExperienceOrb(Level level, Vec3 pos, Vec3 roughly, int value) {
    this(EntityTypes.EXPERIENCE_ORB, level);
    setPos(pos);
    if (!level.isClientSide()) {
      setYRot(this.random.nextFloat() * 360.0F);
      Vec3 randomMovement = new Vec3((
          this.random.nextDouble() * 0.2D - 0.1D) * 2.0D, 
          this.random.nextDouble() * 0.2D * 2.0D, (
          this.random.nextDouble() * 0.2D - 0.1D) * 2.0D);
      if (roughly.lengthSqr() > 0.0D && roughly.dot(randomMovement) < 0.0D)
        randomMovement = randomMovement.scale(-1.0D); 
      double size = getBoundingBox().getSize();
      setPos(pos.add(roughly.normalize().scale(size * 0.5D)));
      setDeltaMovement(randomMovement);
      if (!level.noCollision(getBoundingBox()))
        unstuckIfPossible(size); 
    } 
    setValue(value);
  }
  
  public ExperienceOrb(EntityType<? extends ExperienceOrb> type, Level level) {
    super(type, level);
  }
  
  protected void unstuckIfPossible(double maxDistance) {
    Vec3 center = position().add(0.0D, (double)getBbHeight() / 2.0D, 0.0D);
    VoxelShape allowedCenters = Shapes.create(AABB.ofSize(center, maxDistance, maxDistance, maxDistance));
    level().findFreePosition(this, allowedCenters, center, (double)getBbWidth(), (double)getBbHeight(), (double)getBbWidth())
      .ifPresent(pos -> setPos(pos.add(0.0D, (double)-getBbHeight() / 2.0D, 0.0D)));
  }
  
  protected Entity.MovementEmission getMovementEmission() {
    return Entity.MovementEmission.NONE;
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    entityData.define(DATA_VALUE, Integer.valueOf(0));
  }
  
  protected double getDefaultGravity() {
    return 0.03D;
  }
  
  public void tick() {
    this.interpolation.interpolate();
    if (this.firstTick && level().isClientSide()) {
      this.firstTick = false;
      return;
    } 
    super.tick();
    boolean colliding = !level().noCollision(getBoundingBox());
    if (isEyeInFluid(FluidTags.WATER)) {
      setUnderwaterMovement();
    } else if (!colliding) {
      applyGravity();
    } 
    if (level().getFluidState(blockPosition()).is(FluidTags.LAVA))
      setDeltaMovement(
          (double)((this.random.nextFloat() - this.random.nextFloat()) * 0.2F), 0.20000000298023224D, 
          
          (double)((this.random.nextFloat() - this.random.nextFloat()) * 0.2F)); 
    if (this.tickCount % 20 == 1)
      scanForMerges(); 
    followNearbyPlayer();
    if (this.followingPlayer == null && !level().isClientSide() && colliding) {
      boolean nextColliding = !level().noCollision(getBoundingBox().move(getDeltaMovement()));
      if (nextColliding) {
        moveTowardsClosestSpace(getX(), ((getBoundingBox()).minY + (getBoundingBox()).maxY) / 2.0D, getZ());
        this.needsSync = true;
      } 
    } 
    double fallSpeed = (getDeltaMovement()).y;
    move(MoverType.SELF, getDeltaMovement());
    applyEffectsFromBlocks();
    float friction = getAirDrag();
    if (onGround())
      friction *= level().getBlockState(getBlockPosBelowThatAffectsMyMovement()).getBlock().getFriction(); 
    setDeltaMovement(getDeltaMovement().scale((double)friction));
    if (this.verticalCollisionBelow && fallSpeed < -getGravity())
      setDeltaMovement(new Vec3((getDeltaMovement()).x, -fallSpeed * 0.4D, (getDeltaMovement()).z)); 
    this.age++;
    if (this.age >= 6000)
      discard(); 
  }
  
  protected float getAirDrag() {
    return 0.98F;
  }
  
  private void followNearbyPlayer() {
    if (this.followingPlayer == null || 
      this.followingPlayer.isSpectator() || 
      this.followingPlayer.distanceToSqr(this) > 64.0D) {
      Player nearestPlayer = level().getNearestPlayer(this, 8.0D);
      if (nearestPlayer != null && !nearestPlayer.isSpectator() && !nearestPlayer.isDeadOrDying()) {
        this.followingPlayer = nearestPlayer;
      } else {
        this.followingPlayer = null;
      } 
    } 
    if (this.followingPlayer != null) {
      Vec3 delta = new Vec3(
          this.followingPlayer.getX() - getX(), 
          this.followingPlayer.getY() + (double)this.followingPlayer.getEyeHeight() / 2.0D - getY(), 
          this.followingPlayer.getZ() - getZ());
      double length = delta.lengthSqr();
      double power = 1.0D - Math.sqrt(length) / 8.0D;
      setDeltaMovement(getDeltaMovement().add(delta.normalize().scale(power * power * 0.1D)));
    } 
  }
  
  public BlockPos getBlockPosBelowThatAffectsMyMovement() {
    return getOnPos(0.999999F);
  }
  
  private void scanForMerges() {
    if (level() instanceof ServerLevel) {
      List<ExperienceOrb> orbs = level().getEntities(EntityTypeTest.forClass(ExperienceOrb.class), getBoundingBox().inflate(0.5D), this::canMerge);
      for (ExperienceOrb orb : orbs)
        merge(orb); 
    } 
  }
  
  public static void award(ServerLevel level, Vec3 pos, int amount) {
    awardWithDirection(level, pos, Vec3.ZERO, amount);
  }
  
  public static void awardWithDirection(ServerLevel level, Vec3 pos, Vec3 roughDirection, int amount) {
    while (amount > 0) {
      int newCount = getExperienceValue(amount);
      amount -= newCount;
      if (!tryMergeToExisting(level, pos, newCount))
        level.addFreshEntity(new ExperienceOrb(level, pos, roughDirection, newCount)); 
    } 
  }
  
  private static boolean tryMergeToExisting(ServerLevel level, Vec3 pos, int value) {
    AABB box = AABB.ofSize(pos, 1.0D, 1.0D, 1.0D);
    int id = level.getRandom().nextInt(40);
    List<ExperienceOrb> orbs = level.getEntities(EntityTypeTest.forClass(ExperienceOrb.class), box, orb -> canMerge(orb, id, value));
    if (!orbs.isEmpty()) {
      ExperienceOrb orb = orbs.get(0);
      orb.count++;
      orb.age = 0;
      return true;
    } 
    return false;
  }
  
  private boolean canMerge(ExperienceOrb orb) {
    return (orb != this && 
      canMerge(orb, getId(), getValue()));
  }
  
  private static boolean canMerge(ExperienceOrb orb, int id, int value) {
    return (!orb.isRemoved() && (
      orb.getId() - id) % 40 == 0 && 
      orb.getValue() == value);
  }
  
  private void merge(ExperienceOrb orb) {
    this.count += orb.count;
    this.age = Math.min(this.age, orb.age);
    orb.discard();
  }
  
  private void setUnderwaterMovement() {
    Vec3 movement = getDeltaMovement();
    setDeltaMovement(movement.x * 0.9900000095367432D, 
        
        Math.min(movement.y + 5.000000237487257E-4D, 0.05999999865889549D), movement.z * 0.9900000095367432D);
  }
  
  protected void doWaterSplashEffect() {}
  
  public final boolean hurtClient(DamageSource source) {
    return !isInvulnerableToBase(source);
  }
  
  public final boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    if (isInvulnerableToBase(source))
      return false; 
    markHurt();
    this.health = (int)((float)this.health - damage);
    if (this.health <= 0)
      discard(); 
    return true;
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    output.putShort("Health", (short)this.health);
    output.putShort("Age", (short)this.age);
    output.putShort("Value", (short)getValue());
    output.putInt("Count", this.count);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    this.health = input.getShortOr("Health", (short)5);
    this.age = input.getShortOr("Age", (short)0);
    setValue(input.getShortOr("Value", (short)0));
    this.count = input.<Integer>read("Count", ExtraCodecs.POSITIVE_INT).orElse(Integer.valueOf(1));
  }
  
  public void playerTouch(Player player) {
    ServerPlayer serverPlayer;
    if (player instanceof ServerPlayer) {
      serverPlayer = (ServerPlayer)player;
    } else {
      return;
    } 
    if (player.takeXpDelay == 0) {
      player.takeXpDelay = 2;
      player.take(this, 1);
      int remaining = repairPlayerItems(serverPlayer, getValue());
      if (remaining > 0)
        player.giveExperiencePoints(remaining); 
      this.count--;
      if (this.count == 0)
        discard(); 
    } 
  }
  
  private int repairPlayerItems(ServerPlayer player, int amount) {
    Optional<EnchantedItemInUse> selected = EnchantmentHelper.getRandomItemWith(EnchantmentEffectComponents.REPAIR_WITH_XP, player, ItemStack::isDamaged);
    if (selected.isPresent()) {
      ItemStack itemStack = selected.get().itemStack();
      int toRepairFromXpAmount = EnchantmentHelper.modifyDurabilityToRepairFromXp(player.level(), itemStack, amount);
      int repair = Math.min(toRepairFromXpAmount, itemStack.getDamageValue());
      itemStack.setDamageValue(itemStack.getDamageValue() - repair);
      if (repair > 0) {
        int remaining = amount - repair * amount / toRepairFromXpAmount;
        if (remaining > 0)
          return repairPlayerItems(player, remaining); 
      } 
      return 0;
    } 
    return amount;
  }
  
  public int getValue() {
    return this.entityData.get(DATA_VALUE);
  }
  
  private void setValue(int value) {
    this.entityData.set(DATA_VALUE, Integer.valueOf(value));
  }
  
  public int getIcon() {
    int value = getValue();
    if (value >= 2477)
      return 10; 
    if (value >= 1237)
      return 9; 
    if (value >= 617)
      return 8; 
    if (value >= 307)
      return 7; 
    if (value >= 149)
      return 6; 
    if (value >= 73)
      return 5; 
    if (value >= 37)
      return 4; 
    if (value >= 17)
      return 3; 
    if (value >= 7)
      return 2; 
    if (value >= 3)
      return 1; 
    return 0;
  }
  
  public static int getExperienceValue(int maxValue) {
    if (maxValue >= 2477)
      return 2477; 
    if (maxValue >= 1237)
      return 1237; 
    if (maxValue >= 617)
      return 617; 
    if (maxValue >= 307)
      return 307; 
    if (maxValue >= 149)
      return 149; 
    if (maxValue >= 73)
      return 73; 
    if (maxValue >= 37)
      return 37; 
    if (maxValue >= 17)
      return 17; 
    if (maxValue >= 7)
      return 7; 
    if (maxValue >= 3)
      return 3; 
    return 1;
  }
  
  public boolean isAttackable() {
    return false;
  }
  
  public SoundSource getSoundSource() {
    return SoundSource.AMBIENT;
  }
  
  public InterpolationHandler getInterpolation() {
    return this.interpolation;
  }
}
