package net.minecraft.world.entity.animal.panda;

import com.mojang.serialization.Codec;
import java.util.EnumSet;
import java.util.List;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.Vec3;

public class Panda extends Animal {
  private static final EntityDataAccessor<Integer> UNHAPPY_COUNTER = SynchedEntityData.defineId(Panda.class, EntityDataSerializers.INT);
  
  private static final EntityDataAccessor<Integer> SNEEZE_COUNTER = SynchedEntityData.defineId(Panda.class, EntityDataSerializers.INT);
  
  private static final EntityDataAccessor<Integer> EAT_COUNTER = SynchedEntityData.defineId(Panda.class, EntityDataSerializers.INT);
  
  private static final EntityDataAccessor<Byte> MAIN_GENE_ID = SynchedEntityData.defineId(Panda.class, EntityDataSerializers.BYTE);
  
  private static final EntityDataAccessor<Byte> HIDDEN_GENE_ID = SynchedEntityData.defineId(Panda.class, EntityDataSerializers.BYTE);
  
  private static final EntityDataAccessor<Byte> DATA_ID_FLAGS = SynchedEntityData.defineId(Panda.class, EntityDataSerializers.BYTE);
  
  private static final TargetingConditions BREED_TARGETING = TargetingConditions.forNonCombat().range(8.0D);
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityTypes.PANDA.getDimensions().scale(0.5F)
    .withEyeHeight(0.28125F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.PASSENGER, 0.0F, 0.5625F, 0.0F));
  
  private static final int FLAG_SNEEZE = 2;
  
  private static final int FLAG_ROLL = 4;
  
  private static final int FLAG_SIT = 8;
  
  private static final int FLAG_ON_BACK = 16;
  
  private static final int EAT_TICK_INTERVAL = 5;
  
  public static final int TOTAL_ROLL_STEPS = 32;
  
  private static final int TOTAL_UNHAPPY_TIME = 32;
  
  private boolean gotBamboo;
  
  private boolean didBite;
  
  public int rollCounter;
  
  private Vec3 rollDelta;
  
  private float sitAmount;
  
  private float sitAmountO;
  
  private float onBackAmount;
  
  private float onBackAmountO;
  
  private float rollAmount;
  
  private float rollAmountO;
  
  private PandaLookAtPlayerGoal lookAtPlayerGoal;
  
  public Panda(EntityType<? extends Panda> type, Level level) {
    super((EntityType)type, level);
    if (!isBaby())
      setCanPickUpLoot(true); 
  }
  
  protected boolean canDispenserEquipIntoSlot(EquipmentSlot slot) {
    return (slot == EquipmentSlot.MAINHAND && canPickUpLoot());
  }
  
  public int getUnhappyCounter() {
    return this.entityData.get(UNHAPPY_COUNTER);
  }
  
  public void setUnhappyCounter(int value) {
    this.entityData.set(UNHAPPY_COUNTER, Integer.valueOf(value));
  }
  
  public boolean isSneezing() {
    return getFlag(2);
  }
  
  public boolean isSitting() {
    return getFlag(8);
  }
  
  public void sit(boolean value) {
    setFlag(8, value);
  }
  
  public boolean isOnBack() {
    return getFlag(16);
  }
  
  public void setOnBack(boolean value) {
    setFlag(16, value);
  }
  
  public boolean isEating() {
    return (this.entityData.get(EAT_COUNTER) > 0);
  }
  
  public void eat(boolean value) {
    this.entityData.set(EAT_COUNTER, Integer.valueOf(value ? 1 : 0));
  }
  
  private int getEatCounter() {
    return this.entityData.get(EAT_COUNTER);
  }
  
  private void setEatCounter(int value) {
    this.entityData.set(EAT_COUNTER, Integer.valueOf(value));
  }
  
  public void sneeze(boolean value) {
    setFlag(2, value);
    if (!value)
      setSneezeCounter(0); 
  }
  
  public int getSneezeCounter() {
    return this.entityData.get(SNEEZE_COUNTER);
  }
  
  public void setSneezeCounter(int value) {
    this.entityData.set(SNEEZE_COUNTER, Integer.valueOf(value));
  }
  
  public Gene getMainGene() {
    return Gene.byId(this.entityData.get(MAIN_GENE_ID).byteValue());
  }
  
  public void setMainGene(Gene gene) {
    if (gene.getId() > 6)
      gene = Gene.getRandom(this.random); 
    this.entityData.set(MAIN_GENE_ID, Byte.valueOf((byte)gene.getId()));
  }
  
  public Gene getHiddenGene() {
    return Gene.byId(this.entityData.get(HIDDEN_GENE_ID).byteValue());
  }
  
  public void setHiddenGene(Gene gene) {
    if (gene.getId() > 6)
      gene = Gene.getRandom(this.random); 
    this.entityData.set(HIDDEN_GENE_ID, Byte.valueOf((byte)gene.getId()));
  }
  
  public boolean isRolling() {
    return getFlag(4);
  }
  
  public void roll(boolean value) {
    setFlag(4, value);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(UNHAPPY_COUNTER, Integer.valueOf(0));
    entityData.define(SNEEZE_COUNTER, Integer.valueOf(0));
    entityData.define(MAIN_GENE_ID, Byte.valueOf((byte)0));
    entityData.define(HIDDEN_GENE_ID, Byte.valueOf((byte)0));
    entityData.define(DATA_ID_FLAGS, Byte.valueOf((byte)0));
    entityData.define(EAT_COUNTER, Integer.valueOf(0));
  }
  
  private boolean getFlag(int flag) {
    return ((this.entityData.get(DATA_ID_FLAGS) & flag) != 0);
  }
  
  private void setFlag(int flag, boolean value) {
    byte current = this.entityData.get(DATA_ID_FLAGS);
    if (value) {
      this.entityData.set(DATA_ID_FLAGS, Byte.valueOf((byte)(current | flag)));
    } else {
      this.entityData.set(DATA_ID_FLAGS, Byte.valueOf((byte)(current & (flag ^ 0xFFFFFFFF))));
    } 
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.store("MainGene", Gene.CODEC, getMainGene());
    output.store("HiddenGene", Gene.CODEC, getHiddenGene());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setMainGene(input.<Gene>read("MainGene", Gene.CODEC).orElse(Gene.NORMAL));
    setHiddenGene(input.<Gene>read("HiddenGene", Gene.CODEC).orElse(Gene.NORMAL));
  }
  
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    Panda baby = EntityTypes.PANDA.create(level, EntitySpawnReason.BREEDING);
    if (baby != null) {
      if (partner instanceof Panda) {
        Panda partnerPanda = (Panda)partner;
        baby.setGeneFromParents(this, partnerPanda);
      } 
      baby.setAttributes();
    } 
    return baby;
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(0, new FloatGoal(this));
    this.goalSelector.addGoal(2, new PandaPanicGoal(this, 2.0D));
    this.goalSelector.addGoal(2, new PandaBreedGoal(this, 1.0D));
    this.goalSelector.addGoal(3, new PandaAttackGoal(this, 1.2000000476837158D, true));
    this.goalSelector.addGoal(4, new TemptGoal(this, 1.0D, i -> i.is(ItemTags.PANDA_FOOD), false));
    this.goalSelector.addGoal(6, new PandaAvoidGoal<>(this, Player.class, 8.0F, 2.0D, 2.0D));
    this.goalSelector.addGoal(6, new PandaAvoidGoal<>(this, Monster.class, 4.0F, 2.0D, 2.0D));
    this.goalSelector.addGoal(7, new PandaSitGoal());
    this.goalSelector.addGoal(8, new PandaLieOnBackGoal(this));
    this.goalSelector.addGoal(8, new PandaSneezeGoal(this));
    this.lookAtPlayerGoal = new PandaLookAtPlayerGoal(this, Player.class, 6.0F);
    this.goalSelector.addGoal(9, this.lookAtPlayerGoal);
    this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    this.goalSelector.addGoal(12, new PandaRollGoal(this));
    this.goalSelector.addGoal(13, new FollowParentGoal(this, 1.25D));
    this.goalSelector.addGoal(14, new WaterAvoidingRandomStrollGoal(this, 1.0D));
    this.targetSelector.addGoal(1, new PandaHurtByTargetGoal(this, new Class<?>[0]).setAlertOthers(new Class<?>[0]));
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MOVEMENT_SPEED, 0.15000000596046448D)
      .add(Attributes.ATTACK_DAMAGE, 6.0D);
  }
  
  public enum Gene implements StringRepresentable {
    NORMAL(0, "normal", false),
    LAZY(1, "lazy", false),
    WORRIED(2, "worried", false),
    PLAYFUL(3, "playful", false),
    BROWN(4, "brown", true),
    WEAK(5, "weak", true),
    AGGRESSIVE(6, "aggressive", false);
    
    public static final Codec<Gene> CODEC = StringRepresentable.fromEnum(Gene::values);
    
    private static final IntFunction<Gene> BY_ID = ByIdMap.continuous(Gene::getId, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    
    private static final int MAX_GENE = 6;
    
    private final int id;
    
    private final String name;
    
    private final boolean isRecessive;
    
    Gene(int id, String name, boolean isRecessive) {
      this.id = id;
      this.name = name;
      this.isRecessive = isRecessive;
    }
    
    public int getId() {
      return this.id;
    }
    
    public String getSerializedName() {
      return this.name;
    }
    
    public boolean isRecessive() {
      return this.isRecessive;
    }
    
    private static Gene getVariantFromGenes(Gene mainGene, Gene hiddenGene) {
      if (mainGene.isRecessive()) {
        if (mainGene == hiddenGene)
          return mainGene; 
        return NORMAL;
      } 
      return mainGene;
    }
    
    public static Gene byId(int id) {
      return BY_ID.apply(id);
    }
    
    public static Gene getRandom(RandomSource random) {
      int nextInt = random.nextInt(16);
      if (nextInt == 0)
        return LAZY; 
      if (nextInt == 1)
        return WORRIED; 
      if (nextInt == 2)
        return PLAYFUL; 
      if (nextInt == 4)
        return AGGRESSIVE; 
      if (nextInt < 9)
        return WEAK; 
      if (nextInt < 11)
        return BROWN; 
      return NORMAL;
    }
  }
  
  public Gene getVariant() {
    return Gene.getVariantFromGenes(getMainGene(), getHiddenGene());
  }
  
  public boolean isLazy() {
    return (getVariant() == Gene.LAZY);
  }
  
  public boolean isWorried() {
    return (getVariant() == Gene.WORRIED);
  }
  
  public boolean isPlayful() {
    return (getVariant() == Gene.PLAYFUL);
  }
  
  public boolean isBrown() {
    return (getVariant() == Gene.BROWN);
  }
  
  public boolean isWeak() {
    return (getVariant() == Gene.WEAK);
  }
  
  public boolean isAggressive() {
    return (getVariant() == Gene.AGGRESSIVE);
  }
  
  public boolean canBeLeashed() {
    return false;
  }
  
  public boolean doHurtTarget(ServerLevel level, Entity target) {
    if (!isAggressive())
      this.didBite = true; 
    return super.doHurtTarget(level, target);
  }
  
  public void playAttackSound() {
    playSound(SoundEvents.PANDA_BITE, 1.0F, 1.0F);
  }
  
  public void tick() {
    super.tick();
    if (isWorried())
      if (level().isThundering() && !isInWater()) {
        sit(true);
        eat(false);
      } else if (!isEating()) {
        sit(false);
      }  
    LivingEntity target = getTarget();
    if (target == null) {
      this.gotBamboo = false;
      this.didBite = false;
    } 
    if (getUnhappyCounter() > 0) {
      if (target != null)
        lookAt(target, 90.0F, 90.0F); 
      if (getUnhappyCounter() == 29 || getUnhappyCounter() == 14)
        playSound(SoundEvents.PANDA_CANT_BREED, 1.0F, 1.0F); 
      setUnhappyCounter(getUnhappyCounter() - 1);
    } 
    if (isSneezing()) {
      setSneezeCounter(getSneezeCounter() + 1);
      if (getSneezeCounter() > 20) {
        sneeze(false);
        afterSneeze();
      } else if (getSneezeCounter() == 1) {
        playSound(SoundEvents.PANDA_PRE_SNEEZE, 1.0F, 1.0F);
      } 
    } 
    if (isRolling()) {
      handleRoll();
    } else {
      this.rollCounter = 0;
    } 
    if (isSitting())
      setXRot(0.0F); 
    updateSitAmount();
    handleEating();
    updateOnBackAnimation();
    updateRollAmount();
  }
  
  public boolean isScared() {
    return (isWorried() && level().isThundering());
  }
  
  private void handleEating() {
    if (!isEating() && isSitting() && !isScared() && !getItemBySlot(EquipmentSlot.MAINHAND).isEmpty() && this.random.nextInt(80) == 1) {
      eat(true);
    } else if (getItemBySlot(EquipmentSlot.MAINHAND).isEmpty() || !isSitting()) {
      eat(false);
    } 
    if (isEating()) {
      addEatingParticles();
      if (!level().isClientSide() && getEatCounter() > 80 && this.random.nextInt(20) == 1) {
        if (getEatCounter() > 100 && getItemBySlot(EquipmentSlot.MAINHAND).is(ItemTags.PANDA_EATS_FROM_GROUND)) {
          if (!level().isClientSide()) {
            setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            gameEvent(GameEvent.EAT);
          } 
          sit(false);
        } 
        eat(false);
        return;
      } 
      setEatCounter(getEatCounter() + 1);
    } 
  }
  
  private void addEatingParticles() {
    if (getEatCounter() % 5 == 0) {
      playSound(SoundEvents.PANDA_EAT, 0.5F + 0.5F * (float)this.random.nextInt(2), (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
      ItemStack heldItem = getItemBySlot(EquipmentSlot.MAINHAND);
      if (!heldItem.isEmpty()) {
        ItemParticleOption breakParticle = new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(heldItem));
        for (int i = 0; i < 6; i++) {
          Vec3 velocity = new Vec3(((double)this.random.nextFloat() - 0.5D) * 0.1D, (double)this.random.nextFloat() * 0.1D + 0.1D, ((double)this.random.nextFloat() - 0.5D) * 0.1D)
            .xRot(-getXRot() * 0.017453292F)
            .yRot(-getYRot() * 0.017453292F);
          Vec3 position = new Vec3(((double)this.random.nextFloat() - 0.5D) * 0.8D, (double)-this.random.nextFloat() * 0.6D - 0.3D, 1.0D + ((double)this.random.nextFloat() - 0.5D) * 0.4D)
            .yRot(-this.yBodyRot * 0.017453292F)
            .add(getX(), getEyeY() + 1.0D, getZ());
          level().addParticle(breakParticle, position.x, position.y, position.z, velocity.x, velocity.y + 0.05D, velocity.z);
        } 
      } 
    } 
  }
  
  private void updateSitAmount() {
    this.sitAmountO = this.sitAmount;
    if (isSitting()) {
      this.sitAmount = Math.min(1.0F, this.sitAmount + 0.15F);
    } else {
      this.sitAmount = Math.max(0.0F, this.sitAmount - 0.19F);
    } 
  }
  
  private void updateOnBackAnimation() {
    this.onBackAmountO = this.onBackAmount;
    if (isOnBack()) {
      this.onBackAmount = Math.min(1.0F, this.onBackAmount + 0.15F);
    } else {
      this.onBackAmount = Math.max(0.0F, this.onBackAmount - 0.19F);
    } 
  }
  
  private void updateRollAmount() {
    this.rollAmountO = this.rollAmount;
    if (isRolling()) {
      this.rollAmount = Math.min(1.0F, this.rollAmount + 0.15F);
    } else {
      this.rollAmount = Math.max(0.0F, this.rollAmount - 0.19F);
    } 
  }
  
  public float getSitAmount(float a) {
    return Mth.lerp(a, this.sitAmountO, this.sitAmount);
  }
  
  public float getLieOnBackAmount(float a) {
    return Mth.lerp(a, this.onBackAmountO, this.onBackAmount);
  }
  
  public float getRollAmount(float a) {
    return Mth.lerp(a, this.rollAmountO, this.rollAmount);
  }
  
  private void handleRoll() {
    this.rollCounter++;
    if (this.rollCounter > 32) {
      roll(false);
      return;
    } 
    if (!level().isClientSide()) {
      Vec3 movement = getDeltaMovement();
      if (this.rollCounter == 1) {
        float angle = getYRot() * 0.017453292F;
        float multiplier = isBaby() ? 0.1F : 0.2F;
        this

          
          .rollDelta = new Vec3(movement.x + (double)(-Mth.sin((double)angle) * multiplier), 0.0D, movement.z + (double)(Mth.cos((double)angle) * multiplier));
        setDeltaMovement(this.rollDelta.add(0.0D, 0.27D, 0.0D));
      } else if ((float)this.rollCounter == 7.0F || (float)this.rollCounter == 15.0F || (float)this.rollCounter == 23.0F) {
        setDeltaMovement(0.0D, onGround() ? 0.27D : movement.y, 0.0D);
      } else {
        setDeltaMovement(this.rollDelta.x, movement.y, this.rollDelta.z);
      } 
    } 
  }
  
  private void afterSneeze() {
    Vec3 movement = getDeltaMovement();
    Level level = level();
    level.addParticle(ParticleTypes.SNEEZE, getX() - (double)(getBbWidth() + 1.0F) * 0.5D * (double)Mth.sin((double)(this.yBodyRot * 0.017453292F)), getEyeY() - 0.10000000149011612D, getZ() + (double)(getBbWidth() + 1.0F) * 0.5D * (double)Mth.cos((double)(this.yBodyRot * 0.017453292F)), movement.x, 0.0D, movement.z);
    playSound(SoundEvents.PANDA_SNEEZE, 1.0F, 1.0F);
    List<Panda> pandas = level.getEntitiesOfClass(Panda.class, getBoundingBox().inflate(10.0D));
    for (Panda panda : pandas) {
      if (!panda.isBaby() && panda.onGround() && !panda.isInWater() && panda.canPerformAction())
        panda.jumpFromGround(); 
    } 
    Level level1 = level();
    if (level1 instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level1;
      if (serverLevel.getGameRules().get(GameRules.MOB_DROPS))
        dropFromGiftLootTable(serverLevel, BuiltInLootTables.PANDA_SNEEZE, this::spawnAtLocation); 
    } 
  }
  
  protected void pickUpItem(ServerLevel level, ItemEntity entity) {
    if (getItemBySlot(EquipmentSlot.MAINHAND).isEmpty() && canPickUpAndEat(entity)) {
      onItemPickup(entity);
      ItemStack itemStack = entity.getItem();
      setItemSlot(EquipmentSlot.MAINHAND, itemStack);
      setGuaranteedDrop(EquipmentSlot.MAINHAND);
      take(entity, itemStack.getCount());
      entity.discard();
    } 
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    sit(false);
    return super.hurtServer(level, source, damage);
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    RandomSource random = level.getRandom();
    setMainGene(Gene.getRandom(random));
    setHiddenGene(Gene.getRandom(random));
    setAttributes();
    if (groupData == null)
      groupData = new AgeableMob.AgeableMobGroupData(0.2F); 
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public void setGeneFromParents(Panda parent1, Panda parent2) {
    if (parent2 == null) {
      if (this.random.nextBoolean()) {
        setMainGene(parent1.getOneOfGenesRandomly());
        setHiddenGene(Gene.getRandom(this.random));
      } else {
        setMainGene(Gene.getRandom(this.random));
        setHiddenGene(parent1.getOneOfGenesRandomly());
      } 
    } else if (this.random.nextBoolean()) {
      setMainGene(parent1.getOneOfGenesRandomly());
      setHiddenGene(parent2.getOneOfGenesRandomly());
    } else {
      setMainGene(parent2.getOneOfGenesRandomly());
      setHiddenGene(parent1.getOneOfGenesRandomly());
    } 
    if (this.random.nextInt(32) == 0)
      setMainGene(Gene.getRandom(this.random)); 
    if (this.random.nextInt(32) == 0)
      setHiddenGene(Gene.getRandom(this.random)); 
  }
  
  private Gene getOneOfGenesRandomly() {
    if (this.random.nextBoolean())
      return getMainGene(); 
    return getHiddenGene();
  }
  
  public void setAttributes() {
    if (isWeak())
      getAttribute(Attributes.MAX_HEALTH).setBaseValue(10.0D); 
    if (isLazy())
      getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.07000000029802322D); 
  }
  
  private void tryToSit() {
    if (!isInWater()) {
      setZza(0.0F);
      getNavigation().stop();
      sit(true);
    } 
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack interactionItemStack = player.getItemInHand(hand);
    if (isScared())
      return InteractionResult.PASS; 
    if (isOnBack()) {
      setOnBack(false);
      return InteractionResult.SUCCESS;
    } 
    if (isFood(interactionItemStack)) {
      if (getTarget() != null)
        this.gotBamboo = true; 
      if (canAgeUp()) {
        usePlayerItem(player, hand, interactionItemStack);
        ageUp((int)((float)(-getAge() / 20) * 0.1F), true);
      } else {
        if (isBaby())
          return InteractionResult.PASS; 
        if (!level().isClientSide() && getAge() == 0 && canFallInLove()) {
          usePlayerItem(player, hand, interactionItemStack);
          setInLove(player);
        } else {
          Level level = level();
          if (level instanceof ServerLevel) {
            ServerLevel serverLevel = (ServerLevel)level;
            if (!isSitting() && !isInWater()) {
              tryToSit();
              eat(true);
              ItemStack pandasCurrentItem = getItemBySlot(EquipmentSlot.MAINHAND);
              if (!pandasCurrentItem.isEmpty() && !player.hasInfiniteMaterials())
                spawnAtLocation(serverLevel, pandasCurrentItem); 
              setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(interactionItemStack.getItem(), 1));
              usePlayerItem(player, hand, interactionItemStack);
            } else {
              return InteractionResult.PASS;
            } 
          } else {
            return InteractionResult.PASS;
          } 
        } 
      } 
      return InteractionResult.SUCCESS_SERVER;
    } 
    if (isBaby() && player.isHolding(Items.GOLDEN_DANDELION))
      return super.mobInteract(player, hand); 
    return InteractionResult.PASS;
  }
  
  protected SoundEvent getAmbientSound() {
    if (isAggressive())
      return SoundEvents.PANDA_AGGRESSIVE_AMBIENT; 
    if (isWorried())
      return SoundEvents.PANDA_WORRIED_AMBIENT; 
    return SoundEvents.PANDA_AMBIENT;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(SoundEvents.PANDA_STEP, 0.15F, 1.0F);
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.PANDA_FOOD);
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.PANDA_DEATH;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.PANDA_HURT;
  }
  
  public boolean canPerformAction() {
    return (!isOnBack() && !isScared() && !isEating() && !isRolling() && !isSitting());
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  private static class PandaMoveControl<T extends Panda> extends MoveControl<T> {
    public PandaMoveControl(T mob) {
      super(mob);
    }
    
    public void tick() {
      if (!((Panda)this.mob).canPerformAction())
        return; 
      super.tick();
    }
  }
  
  private static class PandaAttackGoal extends MeleeAttackGoal {
    private final Panda panda;
    
    public PandaAttackGoal(Panda mob, double speedModifier, boolean trackTarget) {
      super(mob, speedModifier, trackTarget);
      this.panda = mob;
    }
    
    public boolean canUse() {
      return (this.panda.canPerformAction() && super.canUse());
    }
  }
  
  private static class PandaLookAtPlayerGoal extends LookAtPlayerGoal {
    private final Panda panda;
    
    public PandaLookAtPlayerGoal(Panda mob, Class<? extends LivingEntity> lookAtType, float lookDistance) {
      super(mob, lookAtType, lookDistance);
      this.panda = mob;
    }
    
    public void setTarget(LivingEntity entity) {
      this.lookAt = entity;
    }
    
    public boolean canContinueToUse() {
      return (this.lookAt != null && super.canContinueToUse());
    }
    
    public boolean canUse() {
      if (this.mob.getRandom().nextFloat() >= this.probability)
        return false; 
      if (this.lookAt == null) {
        ServerLevel level = getServerLevel(this.mob);
        if (this.lookAtType == Player.class) {
          this.lookAt = level.getNearestPlayer(this.lookAtContext, this.mob, this.mob.getX(), this.mob.getEyeY(), this.mob.getZ());
        } else {
          this.lookAt = level.getNearestEntity(this.mob.level().getEntitiesOfClass(this.lookAtType, this.mob.getBoundingBox().inflate((double)this.lookDistance, 3.0D, (double)this.lookDistance), entity -> true), this.lookAtContext, this.mob, this.mob.getX(), this.mob.getEyeY(), this.mob.getZ());
        } 
      } 
      return (this.panda.canPerformAction() && this.lookAt != null);
    }
    
    public void tick() {
      if (this.lookAt != null)
        super.tick(); 
    }
  }
  
  private static class PandaRollGoal extends Goal {
    private final Panda panda;
    
    public PandaRollGoal(Panda panda) {
      this.panda = panda;
      setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
    }
    
    public boolean canUse() {
      if ((!this.panda.isBaby() && !this.panda.isPlayful()) || !this.panda.onGround())
        return false; 
      if (!this.panda.canPerformAction())
        return false; 
      float angle = this.panda.getYRot() * 0.017453292F;
      float xDir = -Mth.sin((double)angle);
      float zDir = Mth.cos((double)angle);
      int xStep = ((double)Math.abs(xDir) > 0.5D) ? Mth.sign((double)xDir) : 0;
      int zStep = ((double)Math.abs(zDir) > 0.5D) ? Mth.sign((double)zDir) : 0;
      if (this.panda.level().getBlockState(this.panda.blockPosition().offset(xStep, -1, zStep)).isAir())
        return true; 
      if (this.panda.isPlayful() && this.panda.random.nextInt(reducedTickDelay(60)) == 1)
        return true; 
      return (this.panda.random.nextInt(reducedTickDelay(500)) == 1);
    }
    
    public boolean canContinueToUse() {
      return false;
    }
    
    public void start() {
      this.panda.roll(true);
    }
    
    public boolean isInterruptable() {
      return false;
    }
  }
  
  private static class PandaSneezeGoal extends Goal {
    private final Panda panda;
    
    public PandaSneezeGoal(Panda panda) {
      this.panda = panda;
    }
    
    public boolean canUse() {
      if (!this.panda.isBaby() || !this.panda.canPerformAction())
        return false; 
      if (this.panda.isWeak() && this.panda.random.nextInt(reducedTickDelay(500)) == 1)
        return true; 
      return (this.panda.random.nextInt(reducedTickDelay(6000)) == 1);
    }
    
    public boolean canContinueToUse() {
      return false;
    }
    
    public void start() {
      this.panda.sneeze(true);
    }
  }
  
  private static class PandaBreedGoal extends BreedGoal {
    private final Panda panda;
    
    private int unhappyCooldown;
    
    public PandaBreedGoal(Panda panda, double speedModifier) {
      super(panda, speedModifier);
      this.panda = panda;
    }
    
    public boolean canUse() {
      if (super.canUse() && this.panda.getUnhappyCounter() == 0) {
        if (!canFindBamboo()) {
          if (this.unhappyCooldown <= this.panda.tickCount) {
            this.panda.setUnhappyCounter(32);
            this.unhappyCooldown = this.panda.tickCount + 600;
            if (this.panda.isEffectiveAi()) {
              Player player = this.level.getNearestPlayer(Panda.BREED_TARGETING, this.panda);
              this.panda.lookAtPlayerGoal.setTarget(player);
            } 
          } 
          return false;
        } 
        return true;
      } 
      return false;
    }
    
    private boolean canFindBamboo() {
      BlockPos pandaPos = this.panda.blockPosition();
      BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
      for (int yOff = 0; yOff < 3; yOff++) {
        for (int r = 0; r < 8; r++) {
          for (int x = 0; x <= r; x = (x > 0) ? -x : (1 - x)) {
            int z = (x < r && x > -r) ? r : 0;
            for (; z <= r; z = (z > 0) ? -z : (1 - z)) {
              pos.setWithOffset(pandaPos, x, yOff, z);
              if (this.level.getBlockState(pos).is(Blocks.BAMBOO))
                return true; 
            } 
          } 
        } 
      } 
      return false;
    }
  }
  
  private static class PandaAvoidGoal<T extends LivingEntity> extends AvoidEntityGoal<T> {
    private final Panda panda;
    
    public PandaAvoidGoal(Panda panda, Class<T> avoidClass, float maxDist, double walkSpeedModifier, double sprintSpeedModifier) {
      super(panda, avoidClass, maxDist, walkSpeedModifier, sprintSpeedModifier, EntitySelector.NO_SPECTATORS);
      this.panda = panda;
    }
    
    public boolean canUse() {
      return (this.panda.isWorried() && this.panda.canPerformAction() && super.canUse());
    }
  }
  
  private static boolean canPickUpAndEat(ItemEntity entity) {
    return (entity.getItem().is(ItemTags.PANDA_EATS_FROM_GROUND) && entity.isAlive() && !entity.hasPickUpDelay());
  }
  
  private class PandaSitGoal extends Goal {
    private int cooldown;
    
    public PandaSitGoal() {
      setFlags(EnumSet.of(Goal.Flag.MOVE));
    }
    
    public boolean canUse() {
      if (this.cooldown > Panda.this.tickCount || Panda.this.isBaby() || Panda.this.isInWater() || !Panda.this.canPerformAction() || Panda.this.getUnhappyCounter() > 0)
        return false; 
      if (!Panda.this.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty())
        return true; 
      return !Panda.this.level().<ItemEntity>getEntitiesOfClass(ItemEntity.class, Panda.this.getBoundingBox().inflate(6.0D, 6.0D, 6.0D), Panda::canPickUpAndEat).isEmpty();
    }
    
    public boolean canContinueToUse() {
      if (Panda.this.isInWater() || (!Panda.this.isLazy() && Panda.this.random.nextInt(reducedTickDelay(600)) == 1))
        return false; 
      if (Panda.this.random.nextInt(reducedTickDelay(2000)) == 1)
        return false; 
      return true;
    }
    
    public void tick() {
      if (!Panda.this.isSitting() && !Panda.this.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty())
        Panda.this.tryToSit(); 
    }
    
    public void start() {
      if (Panda.this.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) {
        List<ItemEntity> items = Panda.this.level().getEntitiesOfClass(ItemEntity.class, Panda.this.getBoundingBox().inflate(8.0D, 8.0D, 8.0D), Panda::canPickUpAndEat);
        if (!items.isEmpty())
          Panda.this.getNavigation().moveTo(items.getFirst(), 1.2000000476837158D); 
      } else {
        Panda.this.tryToSit();
      } 
      this.cooldown = 0;
    }
    
    public void stop() {
      ItemStack itemStack = Panda.this.getItemBySlot(EquipmentSlot.MAINHAND);
      if (!itemStack.isEmpty()) {
        Panda.this.spawnAtLocation(getServerLevel(Panda.this.level()), itemStack);
        Panda.this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        int waitSeconds = Panda.this.isLazy() ? (Panda.this.random.nextInt(50) + 10) : (Panda.this.random.nextInt(150) + 10);
        this.cooldown = Panda.this.tickCount + waitSeconds * 20;
      } 
      Panda.this.sit(false);
    }
  }
  
  private static class PandaLieOnBackGoal extends Goal {
    private final Panda panda;
    
    private int cooldown;
    
    public PandaLieOnBackGoal(Panda panda) {
      this.panda = panda;
    }
    
    public boolean canUse() {
      return (this.cooldown < this.panda.tickCount && this.panda.isLazy() && this.panda.canPerformAction() && this.panda.random.nextInt(reducedTickDelay(400)) == 1);
    }
    
    public boolean canContinueToUse() {
      if (this.panda.isInWater() || (!this.panda.isLazy() && this.panda.random.nextInt(reducedTickDelay(600)) == 1))
        return false; 
      if (this.panda.random.nextInt(reducedTickDelay(2000)) == 1)
        return false; 
      return true;
    }
    
    public void start() {
      this.panda.setOnBack(true);
      this.cooldown = 0;
    }
    
    public void stop() {
      this.panda.setOnBack(false);
      this.cooldown = this.panda.tickCount + 200;
    }
  }
  
  private static class PandaHurtByTargetGoal extends HurtByTargetGoal {
    private final Panda panda;
    
    public PandaHurtByTargetGoal(Panda mob, Class<?>... ignoreDamageFromTheseTypes) {
      super(mob, ignoreDamageFromTheseTypes);
      this.panda = mob;
    }
    
    public boolean canContinueToUse() {
      if (this.panda.gotBamboo || this.panda.didBite) {
        this.panda.setTarget(null);
        return false;
      } 
      return super.canContinueToUse();
    }
    
    protected void alertOther(Mob other, LivingEntity hurtByMob) {
      if (other instanceof Panda && other.isAggressive())
        other.setTarget(hurtByMob); 
    }
  }
  
  private static class PandaPanicGoal extends PanicGoal {
    private final Panda panda;
    
    public PandaPanicGoal(Panda mob, double speedModifier) {
      super(mob, speedModifier, DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES);
      this.panda = mob;
    }
    
    public boolean canContinueToUse() {
      if (this.panda.isSitting()) {
        this.panda.getNavigation().stop();
        return false;
      } 
      return super.canContinueToUse();
    }
  }
}
