package net.minecraft.world.entity.animal.feline;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.CatLieOnBedGoal;
import net.minecraft.world.entity.ai.goal.CatSitOnBlockGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OcelotAttackGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NonTameRandomTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.animal.turtle.Turtle;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.variant.SpawnContext;
import net.minecraft.world.entity.variant.VariantUtils;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;

public class Cat extends TamableAnimal {
  public static final double TEMPT_SPEED_MOD = 0.6D;
  
  public static final double WALK_SPEED_MOD = 0.8D;
  
  public static final double SPRINT_SPEED_MOD = 1.33D;
  
  private static final EntityDataAccessor<Holder<CatVariant>> DATA_VARIANT_ID = SynchedEntityData.defineId(Cat.class, EntityDataSerializers.CAT_VARIANT);
  
  private static final EntityDataAccessor<Boolean> IS_LYING = SynchedEntityData.defineId(Cat.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Boolean> RELAX_STATE_ONE = SynchedEntityData.defineId(Cat.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Integer> DATA_COLLAR_COLOR = SynchedEntityData.defineId(Cat.class, EntityDataSerializers.INT);
  
  private static final EntityDataAccessor<Holder<CatSoundVariant>> DATA_SOUND_VARIANT_ID = SynchedEntityData.defineId(Cat.class, EntityDataSerializers.CAT_SOUND_VARIANT);
  
  private static final ResourceKey<CatVariant> DEFAULT_VARIANT = CatVariants.BLACK;
  
  private static final DyeColor DEFAULT_COLLAR_COLOR = DyeColor.RED;
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.3F, 0.35F)
    .withEyeHeight(0.34375F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.PASSENGER, 0.0F, 0.3125F, 0.0F));
  
  private CatAvoidEntityGoal<Player> avoidPlayersGoal;
  
  private TemptGoal temptGoal;
  
  private float lieDownAmount;
  
  private float lieDownAmountO;
  
  private float lieDownAmountTail;
  
  private float lieDownAmountOTail;
  
  private boolean isLyingOnTopOfSleepingPlayer;
  
  private float relaxStateOneAmount;
  
  private float relaxStateOneAmountO;
  
  public Cat(EntityType<? extends Cat> type, Level level) {
    super((EntityType)type, level);
    reassessTameGoals();
  }
  
  protected void registerGoals() {
    this.temptGoal = new CatTemptGoal(this, 0.6D, i -> i.is(ItemTags.CAT_FOOD), true);
    this.goalSelector.addGoal(1, new FloatGoal(this));
    this.goalSelector.addGoal(1, new TamableAnimal.TamableAnimalPanicGoal(this, 1.5D));
    this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
    this.goalSelector.addGoal(3, new CatRelaxOnOwnerGoal(this));
    this.goalSelector.addGoal(4, this.temptGoal);
    this.goalSelector.addGoal(5, new CatLieOnBedGoal(this, 1.1D, 8));
    this.goalSelector.addGoal(6, new FollowOwnerGoal(this, 1.0D, 10.0F, 5.0F));
    this.goalSelector.addGoal(7, new CatSitOnBlockGoal(this, 0.8D));
    this.goalSelector.addGoal(8, new LeapAtTargetGoal(this, 0.3F));
    this.goalSelector.addGoal(9, new OcelotAttackGoal(this));
    this.goalSelector.addGoal(10, new BreedGoal(this, 0.8D));
    this.goalSelector.addGoal(11, new WaterAvoidingRandomStrollGoal(this, 0.8D, 1.0000001E-5F));
    this.goalSelector.addGoal(12, new LookAtPlayerGoal(this, Player.class, 10.0F));
    this.targetSelector.addGoal(1, new NonTameRandomTargetGoal<>(this, Rabbit.class, false, null));
    this.targetSelector.addGoal(1, new NonTameRandomTargetGoal<>(this, Turtle.class, false, Turtle.BABY_ON_LAND_SELECTOR));
  }
  
  public Holder<CatVariant> getVariant() {
    return this.entityData.<Holder<CatVariant>>get(DATA_VARIANT_ID);
  }
  
  private void setVariant(Holder<CatVariant> variant) {
    this.entityData.set(DATA_VARIANT_ID, variant);
  }
  
  private Holder<CatSoundVariant> getSoundVariant() {
    return this.entityData.<Holder<CatSoundVariant>>get(DATA_SOUND_VARIANT_ID);
  }
  
  private void setSoundVariant(Holder<CatSoundVariant> soundVariant) {
    this.entityData.set(DATA_SOUND_VARIANT_ID, soundVariant);
  }
  
  private CatSoundVariant.CatSoundSet getSoundSet() {
    return isBaby() ? getSoundVariant().value().babySounds() : getSoundVariant().value().adultSounds();
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.CAT_VARIANT)
      return castComponentValue(type, getVariant()); 
    if (type == DataComponents.CAT_SOUND_VARIANT)
      return castComponentValue(type, getSoundVariant()); 
    if (type == DataComponents.CAT_COLLAR)
      return castComponentValue(type, getCollarColor()); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.CAT_VARIANT);
    applyImplicitComponentIfPresent(components, DataComponents.CAT_SOUND_VARIANT);
    applyImplicitComponentIfPresent(components, DataComponents.CAT_COLLAR);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.CAT_VARIANT) {
      setVariant(Cat.<Holder<CatVariant>>castComponentValue(DataComponents.CAT_VARIANT, value));
      return true;
    } 
    if (type == DataComponents.CAT_SOUND_VARIANT) {
      setSoundVariant(Cat.<Holder<CatSoundVariant>>castComponentValue(DataComponents.CAT_SOUND_VARIANT, value));
      return true;
    } 
    if (type == DataComponents.CAT_COLLAR) {
      setCollarColor(Cat.<DyeColor>castComponentValue(DataComponents.CAT_COLLAR, value));
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
  
  public void setLying(boolean value) {
    this.entityData.set(IS_LYING, Boolean.valueOf(value));
  }
  
  public boolean isLying() {
    return this.entityData.get(IS_LYING);
  }
  
  private void setRelaxStateOne(boolean value) {
    this.entityData.set(RELAX_STATE_ONE, Boolean.valueOf(value));
  }
  
  private boolean isRelaxStateOne() {
    return this.entityData.get(RELAX_STATE_ONE);
  }
  
  public DyeColor getCollarColor() {
    return DyeColor.byId(this.entityData.get(DATA_COLLAR_COLOR).intValue());
  }
  
  private void setCollarColor(DyeColor color) {
    this.entityData.set(DATA_COLLAR_COLOR, Integer.valueOf(color.getId()));
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    Registry<CatSoundVariant> catSoundVariants = registryAccess().lookupOrThrow(Registries.CAT_SOUND_VARIANT);
    entityData.define(DATA_VARIANT_ID, VariantUtils.getDefaultOrAny(registryAccess(), DEFAULT_VARIANT));
    Objects.requireNonNull(catSoundVariants);
    entityData.define(DATA_SOUND_VARIANT_ID, catSoundVariants.get(CatSoundVariants.CLASSIC).or(catSoundVariants::getAny).orElseThrow());
    entityData.define(IS_LYING, Boolean.valueOf(false));
    entityData.define(RELAX_STATE_ONE, Boolean.valueOf(false));
    entityData.define(DATA_COLLAR_COLOR, Integer.valueOf(DEFAULT_COLLAR_COLOR.getId()));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    VariantUtils.writeVariant(output, getVariant());
    getSoundVariant().unwrapKey().ifPresent(soundVariant -> output.store("sound_variant", (Codec)ResourceKey.codec(Registries.CAT_SOUND_VARIANT), soundVariant));
    output.store("CollarColor", DyeColor.LEGACY_ID_CODEC, getCollarColor());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    VariantUtils.<CatVariant>readVariant(input, Registries.CAT_VARIANT).ifPresent(this::setVariant);
    input.read("sound_variant", ResourceKey.codec(Registries.CAT_SOUND_VARIANT))
      .flatMap(soundVariant -> registryAccess().<CatSoundVariant>lookupOrThrow(Registries.CAT_SOUND_VARIANT).get(soundVariant)).ifPresent(this::setSoundVariant);
    setCollarColor(input.<DyeColor>read("CollarColor", DyeColor.LEGACY_ID_CODEC).orElse(DEFAULT_COLLAR_COLOR));
  }
  
  public void customServerAiStep(ServerLevel level) {
    if (getMoveControl().hasWanted()) {
      double speed = getMoveControl().getSpeedModifier();
      if (speed == 0.6D) {
        setPose(Pose.CROUCHING);
        setSprinting(false);
      } else if (speed == 1.33D) {
        setPose(Pose.STANDING);
        setSprinting(true);
      } else {
        setPose(Pose.STANDING);
        setSprinting(false);
      } 
    } else {
      setPose(Pose.STANDING);
      setSprinting(false);
    } 
  }
  
  protected SoundEvent getAmbientSound() {
    if (isTame()) {
      if (isInLove())
        return getSoundSet().purrSound().value(); 
      if (this.random.nextInt(4) == 0)
        return getSoundSet().purreowSound().value(); 
      return getSoundSet().ambientSound().value();
    } 
    return getSoundSet().strayAmbientSound().value();
  }
  
  public int getAmbientSoundInterval() {
    return 120;
  }
  
  public void hiss() {
    makeSound(getSoundSet().hissSound().value());
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return getSoundSet().hurtSound().value();
  }
  
  protected SoundEvent getDeathSound() {
    return getSoundSet().deathSound().value();
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MAX_HEALTH, 10.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.30000001192092896D)
      .add(Attributes.ATTACK_DAMAGE, 3.0D);
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  protected void playEatingSound() {
    playSound(getSoundSet().eatSound().value(), 1.0F, 1.0F);
  }
  
  public void tick() {
    super.tick();
    if (this.temptGoal != null && this.temptGoal.isRunning() && !isTame() && this.tickCount % 100 == 0)
      playSound(getSoundSet().begForFoodSound().value(), 1.0F, 1.0F); 
    handleLieDown();
  }
  
  private void handleLieDown() {
    if ((isLying() || isRelaxStateOne()) && this.tickCount % 5 == 0)
      playSound(getSoundSet().purrSound().value(), 0.6F + 0.4F * (this.random.nextFloat() - this.random.nextFloat()), 1.0F); 
    updateLieDownAmount();
    updateRelaxStateOneAmount();
    this.isLyingOnTopOfSleepingPlayer = false;
    if (isLying()) {
      BlockPos catPos = blockPosition();
      List<Player> players = level().getEntitiesOfClass(Player.class, new AABB(catPos).inflate(2.0D, 2.0D, 2.0D));
      for (Player player : players) {
        if (player.isSleeping()) {
          this.isLyingOnTopOfSleepingPlayer = true;
          break;
        } 
      } 
    } 
  }
  
  public boolean isLyingOnTopOfSleepingPlayer() {
    return this.isLyingOnTopOfSleepingPlayer;
  }
  
  private void updateLieDownAmount() {
    this.lieDownAmountO = this.lieDownAmount;
    this.lieDownAmountOTail = this.lieDownAmountTail;
    if (isLying()) {
      this.lieDownAmount = Math.min(1.0F, this.lieDownAmount + 0.15F);
      this.lieDownAmountTail = Math.min(1.0F, this.lieDownAmountTail + 0.08F);
    } else {
      this.lieDownAmount = Math.max(0.0F, this.lieDownAmount - 0.22F);
      this.lieDownAmountTail = Math.max(0.0F, this.lieDownAmountTail - 0.13F);
    } 
  }
  
  private void updateRelaxStateOneAmount() {
    this.relaxStateOneAmountO = this.relaxStateOneAmount;
    if (isRelaxStateOne()) {
      this.relaxStateOneAmount = Math.min(1.0F, this.relaxStateOneAmount + 0.1F);
    } else {
      this.relaxStateOneAmount = Math.max(0.0F, this.relaxStateOneAmount - 0.13F);
    } 
  }
  
  public float getLieDownAmount(float a) {
    return Mth.lerp(a, this.lieDownAmountO, this.lieDownAmount);
  }
  
  public float getLieDownAmountTail(float a) {
    return Mth.lerp(a, this.lieDownAmountOTail, this.lieDownAmountTail);
  }
  
  public float getRelaxStateOneAmount(float a) {
    return Mth.lerp(a, this.relaxStateOneAmountO, this.relaxStateOneAmount);
  }
  
  public Cat getBreedOffspring(ServerLevel level, AgeableMob partner) {
    Cat baby = EntityTypes.CAT.create(level, EntitySpawnReason.BREEDING);
    if (baby != null && partner instanceof Cat) {
      Cat partnerCat = (Cat)partner;
      if (this.random.nextBoolean()) {
        baby.setVariant(getVariant());
      } else {
        baby.setVariant(partnerCat.getVariant());
      } 
      if (isTame()) {
        baby.setOwnerReference(getOwnerReference());
        baby.setTame(true, true);
        DyeColor parent1CollarColor = getCollarColor();
        DyeColor parent2CollarColor = partnerCat.getCollarColor();
        baby.setCollarColor(DyeColor.getMixedColor(level, parent1CollarColor, parent2CollarColor));
      } 
    } 
    return baby;
  }
  
  public boolean canMate(Animal partner) {
    Cat cat;
    if (!isTame())
      return false; 
    if (partner instanceof Cat) {
      cat = (Cat)partner;
    } else {
      return false;
    } 
    return (cat.isTame() && super.canMate(partner));
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    groupData = super.finalizeSpawn(level, difficulty, spawnReason, groupData);
    VariantUtils.<CatVariant>selectVariantToSpawn(SpawnContext.create(level, blockPosition()), Registries.CAT_VARIANT).ifPresent(this::setVariant);
    setSoundVariant(CatSoundVariants.pickRandomSoundVariant(registryAccess(), level.getRandom()));
    return groupData;
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    if (isTame()) {
      if (isOwnedBy(player)) {
        if (itemStack.is(ItemTags.CAT_COLLAR_DYES)) {
          DyeColor color = itemStack.<DyeColor>get(DataComponents.DYE);
          if (color != null && color != getCollarColor()) {
            if (!level().isClientSide()) {
              setCollarColor(color);
              itemStack.consume(1, player);
              setPersistenceRequired();
            } 
            return InteractionResult.SUCCESS;
          } 
        } else if (isFood(itemStack) && getHealth() < getMaxHealth()) {
          if (!level().isClientSide())
            feed(player, hand, itemStack, 1.0F, 1.0F); 
          return InteractionResult.SUCCESS;
        } 
        InteractionResult parentInteraction = super.mobInteract(player, hand);
        if (!parentInteraction.consumesAction()) {
          setOrderedToSit(!isOrderedToSit());
          return InteractionResult.SUCCESS;
        } 
        return parentInteraction;
      } 
    } else if (isFood(itemStack)) {
      if (!level().isClientSide()) {
        usePlayerItem(player, hand, itemStack);
        tryToTame(player);
        setPersistenceRequired();
        playEatingSound();
      } 
      return InteractionResult.SUCCESS;
    } 
    InteractionResult interact = super.mobInteract(player, hand);
    if (interact.consumesAction())
      setPersistenceRequired(); 
    return interact;
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.CAT_FOOD);
  }
  
  public boolean removeWhenFarAway(double distSqr) {
    return (!isTame() && this.tickCount > 2400);
  }
  
  public void setTame(boolean isTame, boolean includeSideEffects) {
    super.setTame(isTame, includeSideEffects);
    reassessTameGoals();
  }
  
  protected void reassessTameGoals() {
    if (this.avoidPlayersGoal == null)
      this.avoidPlayersGoal = new CatAvoidEntityGoal<>(this, Player.class, 16.0F, 0.8D, 1.33D); 
    this.goalSelector.removeGoal(this.avoidPlayersGoal);
    if (!isTame())
      this.goalSelector.addGoal(4, this.avoidPlayersGoal); 
  }
  
  private void tryToTame(Player player) {
    if (this.random.nextInt(3) == 0) {
      tame(player);
      setOrderedToSit(true);
      level().broadcastEntityEvent(this, (byte)7);
    } else {
      level().broadcastEntityEvent(this, (byte)6);
    } 
  }
  
  public boolean isSteppingCarefully() {
    return (isCrouching() || super.isSteppingCarefully());
  }
  
  private static class CatAvoidEntityGoal<T extends LivingEntity> extends AvoidEntityGoal<T> {
    private final Cat cat;
    
    public CatAvoidEntityGoal(Cat cat, Class<T> avoidClass, float maxDist, double walkSpeedModifier, double sprintSpeedModifier) {
      super(cat, avoidClass, maxDist, walkSpeedModifier, sprintSpeedModifier, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
      this.cat = cat;
    }
    
    public boolean canUse() {
      return (!this.cat.isTame() && super.canUse());
    }
    
    public boolean canContinueToUse() {
      return (!this.cat.isTame() && super.canContinueToUse());
    }
  }
  
  private static class CatTemptGoal extends TemptGoal {
    private Player selectedPlayer;
    
    private final Cat cat;
    
    public CatTemptGoal(Cat mob, double speedModifier, Predicate<ItemStack> items, boolean canScare) {
      super(mob, speedModifier, items, canScare);
      this.cat = mob;
    }
    
    public void tick() {
      super.tick();
      if (this.selectedPlayer == null && this.mob.getRandom().nextInt(adjustedTickDelay(600)) == 0) {
        this.selectedPlayer = this.player;
      } else if (this.mob.getRandom().nextInt(adjustedTickDelay(500)) == 0) {
        this.selectedPlayer = null;
      } 
    }
    
    protected boolean canScare() {
      if (this.selectedPlayer != null && this.selectedPlayer.equals(this.player))
        return false; 
      return super.canScare();
    }
    
    public boolean canUse() {
      return (super.canUse() && !this.cat.isTame());
    }
  }
  
  private static class CatRelaxOnOwnerGoal extends Goal {
    private final Cat cat;
    
    private Player ownerPlayer;
    
    private BlockPos goalPos;
    
    private int onBedTicks;
    
    public CatRelaxOnOwnerGoal(Cat cat) {
      this.cat = cat;
    }
    
    public boolean canUse() {
      if (!this.cat.isTame())
        return false; 
      if (this.cat.isOrderedToSit())
        return false; 
      LivingEntity owner = this.cat.getOwner();
      if (owner instanceof Player) {
        Player playerOwner = (Player)owner;
        this.ownerPlayer = playerOwner;
        if (!owner.isSleeping())
          return false; 
        if (this.cat.distanceToSqr(this.ownerPlayer) > 100.0D)
          return false; 
        BlockPos ownerPos = this.ownerPlayer.blockPosition();
        BlockState ownerPosState = this.cat.level().getBlockState(ownerPos);
        if (ownerPosState.is(BlockTags.BEDS)) {
          this.goalPos = ownerPosState.getOptionalValue(BedBlock.FACING).map(bedDir -> ownerPos.relative(bedDir.getOpposite())).orElseGet(() -> new BlockPos(ownerPos));
          return !spaceIsOccupied();
        } 
      } 
      return false;
    }
    
    private boolean spaceIsOccupied() {
      List<Cat> cats = this.cat.level().getEntitiesOfClass(Cat.class, new AABB(this.goalPos).inflate(2.0D));
      for (Cat otherCat : cats) {
        if (otherCat != this.cat && (otherCat.isLying() || otherCat.isRelaxStateOne()))
          return true; 
      } 
      return false;
    }
    
    public boolean canContinueToUse() {
      return (this.cat.isTame() && !this.cat.isOrderedToSit() && this.ownerPlayer != null && this.ownerPlayer.isSleeping() && this.goalPos != null && !spaceIsOccupied());
    }
    
    public void start() {
      if (this.goalPos != null) {
        this.cat.setInSittingPose(false);
        this.cat.getNavigation().moveTo((double)this.goalPos.getX(), (double)this.goalPos.getY(), (double)this.goalPos.getZ(), 1.100000023841858D);
      } 
    }
    
    public void stop() {
      this.cat.setLying(false);
      if (this.ownerPlayer.getSleepTimer() >= 100 && 
        this.cat.level().getRandom().nextFloat() < this.cat.level().environmentAttributes().getValue(EnvironmentAttributes.CAT_WAKING_UP_GIFT_CHANCE, this.cat.position()))
        giveMorningGift(); 
      this.onBedTicks = 0;
      this.cat.setRelaxStateOne(false);
      this.cat.getNavigation().stop();
    }
    
    private void giveMorningGift() {
      RandomSource random = this.cat.getRandom();
      BlockPos.MutableBlockPos catPos = new BlockPos.MutableBlockPos();
      catPos.set(this.cat.isLeashed() ? this.cat.getLeashHolder().blockPosition() : this.cat.blockPosition());
      this.cat.randomTeleport((double)(catPos.getX() + random.nextInt(11) - 5), (double)(catPos.getY() + random.nextInt(5) - 2), (double)(catPos.getZ() + random.nextInt(11) - 5), false);
      catPos.set(this.cat.blockPosition());
      this.cat.dropFromGiftLootTable(getServerLevel(this.cat), BuiltInLootTables.CAT_MORNING_GIFT, (level, itemStack) -> 
          level.addFreshEntity(new ItemEntity(level, (double)catPos.getX() - (double)Mth.sin((double)(this.cat.yBodyRot * 0.017453292F)), (double)catPos.getY(), (double)catPos.getZ() + (double)Mth.cos((double)(this.cat.yBodyRot * 0.017453292F)), itemStack)));
    }
    
    public void tick() {
      if (this.ownerPlayer != null && this.goalPos != null) {
        this.cat.setInSittingPose(false);
        this.cat.getNavigation().moveTo((double)this.goalPos.getX(), (double)this.goalPos.getY(), (double)this.goalPos.getZ(), 1.100000023841858D);
        if (this.cat.distanceToSqr(this.ownerPlayer) < 2.5D) {
          this.onBedTicks++;
          if (this.onBedTicks > adjustedTickDelay(16)) {
            this.cat.setLying(true);
            this.cat.setRelaxStateOne(false);
          } else {
            this.cat.lookAt(this.ownerPlayer, 45.0F, 45.0F);
            this.cat.setRelaxStateOne(true);
          } 
        } else {
          this.cat.setLying(false);
        } 
      } 
    }
  }
}
