package net.minecraft.world.entity.npc.villager;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiPredicate;
import net.minecraft.SharedConstants;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.SpawnUtil;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ReputationEventHandler;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.ActivityData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.VillagerGoalPackages;
import net.minecraft.world.entity.ai.gossip.GossipContainer;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.entity.ai.sensing.GolemSensor;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.ai.village.ReputationEventType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.timeline.Timeline;
import net.minecraft.world.timeline.Timelines;
import org.slf4j.Logger;

public class Villager extends AbstractVillager implements VillagerDataHolder, ReputationEventHandler {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final EntityDataAccessor<VillagerData> DATA_VILLAGER_DATA = SynchedEntityData.defineId(Villager.class, EntityDataSerializers.VILLAGER_DATA);
  
  private static final EntityDataAccessor<Boolean> DATA_VILLAGER_DATA_FINALIZED = SynchedEntityData.defineId(Villager.class, EntityDataSerializers.BOOLEAN);
  
  public static final int BREEDING_FOOD_THRESHOLD = 12;
  
  public static final Map<Item, Integer> FOOD_POINTS = (Map<Item, Integer>)ImmutableMap.of(Items.BREAD, 
      Integer.valueOf(4), Items.POTATO, 
      Integer.valueOf(1), Items.CARROT, 
      Integer.valueOf(1), Items.BEETROOT, 
      Integer.valueOf(1));
  
  private static final int MAX_GOSSIP_TOPICS = 10;
  
  private static final int GOSSIP_COOLDOWN = 1200;
  
  private static final int GOSSIP_DECAY_INTERVAL = 24000;
  
  private static final int HOW_FAR_AWAY_TO_TALK_TO_OTHER_VILLAGERS_ABOUT_GOLEMS = 10;
  
  private static final int HOW_MANY_VILLAGERS_NEED_TO_AGREE_TO_SPAWN_A_GOLEM = 5;
  
  private static final long TIME_SINCE_SLEEPING_FOR_GOLEM_SPAWNING = 24000L;
  
  @VisibleForTesting
  public static final float SPEED_MODIFIER = 0.5F;
  
  private static final int DEFAULT_XP = 0;
  
  private static final byte DEFAULT_FOOD_LEVEL = 0;
  
  private static final int DEFAULT_LAST_RESTOCK = 0;
  
  private static final int DEFAULT_LAST_GOSSIP_DECAY = 0;
  
  private static final int DEFAULT_RESTOCKS_TODAY = 0;
  
  private static final boolean DEFAULT_ASSIGN_PROFESSION_WHEN_SPAWNED = false;
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.49F, 0.98F).withEyeHeight(0.63F);
  
  private int updateMerchantTimer;
  
  private boolean increaseProfessionLevelOnUpdate;
  
  private Player lastTradedPlayer;
  
  private boolean chasing;
  
  private int foodLevel = 0;
  
  private final GossipContainer gossips = new GossipContainer();
  
  private long lastGossipTime;
  
  private long lastGossipDecayTime = 0L;
  
  private int villagerXp = 0;
  
  private long lastRestockGameTime = 0L;
  
  private int numberOfRestocksToday = 0;
  
  private long lastRestockCheckDay;
  
  private boolean assignProfessionWhenSpawned = false;
  
  private static final Brain.Provider<Villager> BRAIN_PROVIDER;
  
  static {
    BRAIN_PROVIDER = Brain.provider(
        (Collection)List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.NEAREST_PLAYERS, SensorType.NEAREST_ITEMS, SensorType.NEAREST_BED, SensorType.HURT_BY, SensorType.VILLAGER_HOSTILES, SensorType.VILLAGER_BABIES, SensorType.SECONDARY_POIS, SensorType.GOLEM_DETECTED), body -> {
          Holder<VillagerProfession> profession = body.getVillagerData().profession();
          List<ActivityData<Villager>> activities = new ArrayList<>();
          if (body.isBaby()) {
            activities.add(ActivityData.create(Activity.PLAY, VillagerGoalPackages.getPlayPackage(0.5F)));
          } else {
            activities.add(ActivityData.create(Activity.WORK, VillagerGoalPackages.getWorkPackage(profession, 0.5F), (Set<Pair<MemoryModuleType<?>, MemoryStatus>>)ImmutableSet.of(Pair.of(MemoryModuleType.JOB_SITE, MemoryStatus.VALUE_PRESENT))));
          } 
          activities.add(ActivityData.create(Activity.CORE, VillagerGoalPackages.getCorePackage(profession, 0.5F)));
          activities.add(ActivityData.create(Activity.MEET, VillagerGoalPackages.getMeetPackage(0.5F), (Set<Pair<MemoryModuleType<?>, MemoryStatus>>)ImmutableSet.of(Pair.of(MemoryModuleType.MEETING_POINT, MemoryStatus.VALUE_PRESENT))));
          activities.add(ActivityData.create(Activity.REST, VillagerGoalPackages.getRestPackage(0.5F)));
          activities.add(ActivityData.create(Activity.IDLE, VillagerGoalPackages.getIdlePackage(0.5F)));
          activities.add(ActivityData.create(Activity.PANIC, VillagerGoalPackages.getPanicPackage(0.5F)));
          activities.add(ActivityData.create(Activity.PRE_RAID, VillagerGoalPackages.getPreRaidPackage(0.5F)));
          activities.add(ActivityData.create(Activity.RAID, VillagerGoalPackages.getRaidPackage(0.5F)));
          activities.add(ActivityData.create(Activity.HIDE, VillagerGoalPackages.getHidePackage(0.5F)));
          return activities;
        });
  }
  
  public static final Map<MemoryModuleType<GlobalPos>, BiPredicate<Villager, Holder<PoiType>>> POI_MEMORIES = (Map<MemoryModuleType<GlobalPos>, BiPredicate<Villager, Holder<PoiType>>>)ImmutableMap.of(MemoryModuleType.HOME, (villager, poiType) -> 
      poiType.is(PoiTypes.HOME), MemoryModuleType.JOB_SITE, (villager, poiType) -> 
      villager.getVillagerData().profession().value().heldJobSite().test(poiType), MemoryModuleType.POTENTIAL_JOB_SITE, (villager, poiType) -> 
      VillagerProfession.ALL_ACQUIRABLE_JOBS.test(poiType), MemoryModuleType.MEETING_POINT, (villager, poiType) -> 
      poiType.is(PoiTypes.MEETING));
  
  public Villager(EntityType<? extends Villager> type, Level level) {
    this(type, level, VillagerType.PLAINS);
  }
  
  public Villager(EntityType<? extends Villager> entityType, Level level, ResourceKey<VillagerType> type) {
    this(entityType, level, level.registryAccess().getOrThrow(type));
  }
  
  public Villager(EntityType<? extends Villager> entityType, Level level, Holder<VillagerType> type) {
    super((EntityType)entityType, level);
    getNavigation().setCanOpenDoors(true);
    getNavigation().setCanFloat(true);
    getNavigation().setRequiredPathLength(48.0F);
    setCanPickUpLoot(true);
    setVillagerData(getVillagerData().withType(type).withProfession(level.registryAccess(), VillagerProfession.NONE));
  }
  
  public Brain<Villager> getBrain() {
    return (Brain)super.getBrain();
  }
  
  protected Brain<Villager> makeBrain(Brain.Packed packedBrain) {
    Brain<Villager> brain = BRAIN_PROVIDER.makeBrain(this, packedBrain);
    registerBrainGoals(brain);
    return brain;
  }
  
  public void refreshBrain(ServerLevel level) {
    Brain<Villager> oldBrain = getBrain();
    oldBrain.stopAll(level, this);
    this.brain = BRAIN_PROVIDER.makeBrain(this, oldBrain.pack());
    registerBrainGoals(getBrain());
  }
  
  private void registerBrainGoals(Brain<Villager> brain) {
    if (isBaby()) {
      brain.setSchedule(EnvironmentAttributes.BABY_VILLAGER_ACTIVITY);
    } else {
      brain.setSchedule(EnvironmentAttributes.VILLAGER_ACTIVITY);
    } 
    brain.updateActivityFromSchedule(level().environmentAttributes(), level().getGameTime(), position());
  }
  
  protected void ageBoundaryReached() {
    super.ageBoundaryReached();
    if (level() instanceof ServerLevel)
      refreshBrain((ServerLevel)level()); 
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Mob.createMobAttributes()
      .add(Attributes.MOVEMENT_SPEED, 0.5D);
  }
  
  public boolean assignProfessionWhenSpawned() {
    return this.assignProfessionWhenSpawned;
  }
  
  protected void customServerAiStep(ServerLevel level) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("villagerBrain");
    getBrain().tick(level, this);
    profiler.pop();
    if (this.assignProfessionWhenSpawned)
      this.assignProfessionWhenSpawned = false; 
    if (!isTrading() && this.updateMerchantTimer > 0) {
      this.updateMerchantTimer--;
      if (this.updateMerchantTimer <= 0) {
        if (this.increaseProfessionLevelOnUpdate) {
          increaseMerchantCareer(level);
          this.increaseProfessionLevelOnUpdate = false;
        } 
        addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
      } 
    } 
    if (this.lastTradedPlayer != null) {
      level.onReputationEvent(ReputationEventType.TRADE, this.lastTradedPlayer, this);
      level.broadcastEntityEvent(this, (byte)14);
      this.lastTradedPlayer = null;
    } 
    if (!isNoAi() && this.random.nextInt(100) == 0) {
      Raid raid = level.getRaidAt(blockPosition());
      if (raid != null && raid.isActive() && !raid.isOver())
        level.broadcastEntityEvent(this, (byte)42); 
    } 
    if (getVillagerData().profession().is(VillagerProfession.NONE) && isTrading())
      stopTrading(); 
    super.customServerAiStep(level);
  }
  
  public void tick() {
    super.tick();
    if (getUnhappyCounter() > 0)
      setUnhappyCounter(getUnhappyCounter() - 1); 
    maybeDecayGossip();
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    if (!itemStack.is(Items.VILLAGER_SPAWN_EGG) && isAlive() && !isTrading() && !isSleeping()) {
      if (isBaby()) {
        setUnhappy();
        return InteractionResult.SUCCESS;
      } 
      if (!level().isClientSide()) {
        boolean noOffers = getOffers().isEmpty();
        if (hand == InteractionHand.MAIN_HAND) {
          if (noOffers)
            setUnhappy(); 
          player.awardStat(Stats.TALKED_TO_VILLAGER);
        } 
        if (noOffers)
          return InteractionResult.CONSUME; 
        startTrading(player);
      } 
      return InteractionResult.SUCCESS;
    } 
    return super.mobInteract(player, hand);
  }
  
  private void setUnhappy() {
    setUnhappyCounter(40);
    if (!level().isClientSide())
      makeSound(SoundEvents.VILLAGER_NO); 
  }
  
  private void startTrading(Player player) {
    updateSpecialPrices(player);
    setTradingPlayer(player);
    openTradingScreen(player, getDisplayName(), getVillagerData().level());
  }
  
  public void setTradingPlayer(Player player) {
    boolean shouldStop = (getTradingPlayer() != null && player == null);
    super.setTradingPlayer(player);
    if (shouldStop)
      stopTrading(); 
  }
  
  protected void stopTrading() {
    super.stopTrading();
    resetSpecialPrices();
  }
  
  private void resetSpecialPrices() {
    if (level().isClientSide())
      return; 
    for (MerchantOffer offer : (Iterable<MerchantOffer>)getOffers())
      offer.resetSpecialPriceDiff(); 
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  public boolean canRestock() {
    return true;
  }
  
  public void restock() {
    updateDemand();
    for (MerchantOffer offer : (Iterable<MerchantOffer>)getOffers())
      offer.resetUses(); 
    resendOffersToTradingPlayer();
    this.lastRestockGameTime = level().getGameTime();
    this.numberOfRestocksToday++;
  }
  
  private void resendOffersToTradingPlayer() {
    MerchantOffers offers = getOffers();
    Player tradingPlayer = getTradingPlayer();
    if (tradingPlayer != null && !offers.isEmpty())
      tradingPlayer.sendMerchantOffers(tradingPlayer.containerMenu.containerId, offers, getVillagerData().level(), getVillagerXp(), showProgressBar(), canRestock()); 
  }
  
  private boolean needsToRestock() {
    for (MerchantOffer offer : (Iterable<MerchantOffer>)getOffers()) {
      if (offer.needsRestock())
        return true; 
    } 
    return false;
  }
  
  private boolean allowedToRestock() {
    return (this.numberOfRestocksToday == 0 || (this.numberOfRestocksToday < 2 && level().getGameTime() > this.lastRestockGameTime + 2400L));
  }
  
  public boolean shouldRestock(ServerLevel level) {
    long halfDayPassedTime = this.lastRestockGameTime + 12000L;
    long gameTime = level().getGameTime();
    boolean isNewDay = (gameTime > halfDayPassedTime);
    long currentDay = (long)level().registryAccess().<Timeline>get(Timelines.OVERWORLD_DAY).map(timeline -> timeline.value().getPeriodCount(level.clockManager())).orElse(Integer.valueOf(0));
    isNewDay |= (this.lastRestockCheckDay > 0L && currentDay > this.lastRestockCheckDay) ? true : false;
    this.lastRestockCheckDay = currentDay;
    if (isNewDay) {
      this.lastRestockGameTime = gameTime;
      resetNumberOfRestocks();
    } 
    return (allowedToRestock() && needsToRestock());
  }
  
  private void catchUpDemand() {
    int missedUpdates = 2 - this.numberOfRestocksToday;
    if (missedUpdates > 0)
      for (MerchantOffer offer : (Iterable<MerchantOffer>)getOffers())
        offer.resetUses();  
    for (int i = 0; i < missedUpdates; i++)
      updateDemand(); 
    resendOffersToTradingPlayer();
  }
  
  private void updateDemand() {
    for (MerchantOffer offer : (Iterable<MerchantOffer>)getOffers())
      offer.updateDemand(); 
  }
  
  private void updateSpecialPrices(Player player) {
    int reputation = getPlayerReputation(player);
    if (reputation != 0)
      for (MerchantOffer offer : (Iterable<MerchantOffer>)getOffers())
        offer.addToSpecialPriceDiff(-Mth.floor((float)reputation * offer.getPriceMultiplier()));  
    if (player.hasEffect(MobEffects.HERO_OF_THE_VILLAGE)) {
      MobEffectInstance effect = player.getEffect(MobEffects.HERO_OF_THE_VILLAGE);
      int amplifier = effect.getAmplifier();
      for (MerchantOffer offer : (Iterable<MerchantOffer>)getOffers()) {
        double modifier = 0.3D + 0.0625D * (double)amplifier;
        int costReduction = (int)Math.floor(modifier * (double)offer.getBaseCostA().getCount());
        offer.addToSpecialPriceDiff(-Math.max(costReduction, 1));
      } 
    } 
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_VILLAGER_DATA, createDefaultVillagerData());
    entityData.define(DATA_VILLAGER_DATA_FINALIZED, Boolean.valueOf(false));
  }
  
  public static VillagerData createDefaultVillagerData() {
    return new VillagerData(BuiltInRegistries.VILLAGER_TYPE.getOrThrow(VillagerType.PLAINS), BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(VillagerProfession.NONE), 1);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.store("VillagerData", VillagerData.CODEC, getVillagerData());
    output.putBoolean("VillagerDataFinalized", this.entityData.get(DATA_VILLAGER_DATA_FINALIZED).booleanValue());
    output.putByte("FoodLevel", (byte)this.foodLevel);
    output.store("Gossips", GossipContainer.CODEC, this.gossips);
    output.putInt("Xp", this.villagerXp);
    output.putLong("LastRestock", this.lastRestockGameTime);
    output.putLong("LastGossipDecay", this.lastGossipDecayTime);
    output.putInt("RestocksToday", this.numberOfRestocksToday);
    if (this.assignProfessionWhenSpawned)
      output.putBoolean("AssignProfessionWhenSpawned", true); 
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    Optional<VillagerData> villagerDataOptional = input.read("VillagerData", VillagerData.CODEC);
    if (input.getBooleanOr("VillagerDataFinalized", false) || villagerDataOptional.isPresent()) {
      this.entityData.set(DATA_VILLAGER_DATA_FINALIZED, Boolean.valueOf(true));
      VillagerData villagerData = villagerDataOptional.orElseGet(Villager::createDefaultVillagerData);
      this.entityData.set(DATA_VILLAGER_DATA, villagerData);
    } 
    this.foodLevel = input.getByteOr("FoodLevel", (byte)0);
    this.gossips.clear();
    Objects.requireNonNull(this.gossips);
    input.<GossipContainer>read("Gossips", GossipContainer.CODEC).ifPresent(this.gossips::putAll);
    this.villagerXp = input.getIntOr("Xp", 0);
    this.lastRestockGameTime = input.getLongOr("LastRestock", 0L);
    this.lastGossipDecayTime = input.getLongOr("LastGossipDecay", 0L);
    if (level() instanceof ServerLevel)
      refreshBrain((ServerLevel)level()); 
    this.numberOfRestocksToday = input.getIntOr("RestocksToday", 0);
    this.assignProfessionWhenSpawned = input.getBooleanOr("AssignProfessionWhenSpawned", false);
  }
  
  public boolean removeWhenFarAway(double distSqr) {
    return false;
  }
  
  protected SoundEvent getAmbientSound() {
    if (isSleeping())
      return null; 
    if (isTrading())
      return SoundEvents.VILLAGER_TRADE; 
    return SoundEvents.VILLAGER_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.VILLAGER_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.VILLAGER_DEATH;
  }
  
  public void playWorkSound() {
    makeSound(getVillagerData().profession().value().workSound());
  }
  
  public void setVillagerData(VillagerData data) {
    VillagerData currentData = getVillagerData();
    if (!currentData.profession().equals(data.profession()))
      this.offers = null; 
    this.entityData.set(DATA_VILLAGER_DATA, data);
  }
  
  public boolean getVillagerDataFinalized() {
    return this.entityData.get(DATA_VILLAGER_DATA_FINALIZED);
  }
  
  public void setVillagerDataFinalized(boolean villagerDataFinalized) {
    this.entityData.set(DATA_VILLAGER_DATA_FINALIZED, Boolean.valueOf(villagerDataFinalized));
  }
  
  public VillagerData getVillagerData() {
    return this.entityData.<VillagerData>get(DATA_VILLAGER_DATA);
  }
  
  protected void rewardTradeXp(MerchantOffer offer) {
    int popXp = 3 + this.random.nextInt(4);
    this.villagerXp += offer.getXp();
    this.lastTradedPlayer = getTradingPlayer();
    if (shouldIncreaseLevel()) {
      this.updateMerchantTimer = 40;
      this.increaseProfessionLevelOnUpdate = true;
      popXp += 5;
    } 
    if (offer.shouldRewardExp())
      level().addFreshEntity(new ExperienceOrb(level(), getX(), getY() + 0.5D, getZ(), popXp)); 
  }
  
  public void setLastHurtByMob(LivingEntity hurtBy) {
    if (hurtBy != null && level() instanceof ServerLevel) {
      ((ServerLevel)level()).onReputationEvent(ReputationEventType.VILLAGER_HURT, hurtBy, this);
      if (isAlive() && hurtBy instanceof Player)
        level().broadcastEntityEvent(this, (byte)13); 
    } 
    super.setLastHurtByMob(hurtBy);
  }
  
  public void die(DamageSource source) {
    LOGGER.info("Villager {} died, message: '{}'", this, source.getLocalizedDeathMessage(this).getString());
    Entity murderer = source.getEntity();
    if (murderer != null)
      tellWitnessesThatIWasMurdered(murderer); 
    releaseAllPois();
    super.die(source);
  }
  
  private void releaseAllPois() {
    releasePoi(MemoryModuleType.HOME);
    releasePoi(MemoryModuleType.JOB_SITE);
    releasePoi(MemoryModuleType.POTENTIAL_JOB_SITE);
    releasePoi(MemoryModuleType.MEETING_POINT);
  }
  
  private void tellWitnessesThatIWasMurdered(Entity murderer) {
    ServerLevel serverLevel;
    Level level = level();
    if (level instanceof ServerLevel) {
      serverLevel = (ServerLevel)level;
    } else {
      return;
    } 
    Optional<NearestVisibleLivingEntities> witnesses = this.brain.getMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES);
    if (witnesses.isEmpty())
      return; 
    Objects.requireNonNull(ReputationEventHandler.class);
    witnesses.get().findAll(ReputationEventHandler.class::isInstance)
      .forEach(witness -> serverLevel.onReputationEvent(ReputationEventType.VILLAGER_KILLED, murderer, (ReputationEventHandler)witness));
  }
  
  public void releasePoi(MemoryModuleType<GlobalPos> memoryType) {
    if (!(level() instanceof ServerLevel))
      return; 
    MinecraftServer server = ((ServerLevel)level()).getServer();
    this.brain.<GlobalPos>getMemory(memoryType).ifPresent(memory -> {
          ServerLevel poiLevel = server.getLevel(memory.dimension());
          if (poiLevel == null)
            return; 
          PoiManager poiManager = poiLevel.getPoiManager();
          Optional<Holder<PoiType>> type = poiManager.getType(memory.pos());
          BiPredicate<Villager, Holder<PoiType>> poiTypePredicate = POI_MEMORIES.get(memoryType);
          if (type.isPresent() && poiTypePredicate.test(this, type.get())) {
            poiManager.release(memory.pos());
            poiLevel.debugSynchronizers().updatePoi(memory.pos());
          } 
        });
  }
  
  public boolean canBreed() {
    return (this.foodLevel + countFoodPointsInInventory() >= 12 && !isSleeping() && getAge() == 0);
  }
  
  private boolean hungry() {
    return (this.foodLevel < 12);
  }
  
  private void eatUntilFull() {
    if (!hungry() || countFoodPointsInInventory() == 0)
      return; 
    for (int slot = 0; slot < getInventory().getContainerSize(); slot++) {
      ItemStack itemStack = getInventory().getItem(slot);
      if (!itemStack.isEmpty()) {
        Integer value = FOOD_POINTS.get(itemStack.getItem());
        if (value != null) {
          int itemCount = itemStack.getCount();
          for (int count = itemCount; count > 0; count--) {
            this.foodLevel += value;
            getInventory().removeItem(slot, 1);
            if (!hungry())
              return; 
          } 
        } 
      } 
    } 
  }
  
  public int getPlayerReputation(Player player) {
    return this.gossips.getReputation(player.getUUID(), t -> true);
  }
  
  private void digestFood(int amount) {
    this.foodLevel -= amount;
  }
  
  public void eatAndDigestFood() {
    eatUntilFull();
    digestFood(12);
  }
  
  public void setOffers(MerchantOffers offers) {
    this.offers = offers;
  }
  
  private boolean shouldIncreaseLevel() {
    int currentLevel = getVillagerData().level();
    return (VillagerData.canLevelUp(currentLevel) && this.villagerXp >= VillagerData.getMaxXpPerLevel(currentLevel));
  }
  
  private void increaseMerchantCareer(ServerLevel level) {
    setVillagerData(getVillagerData().withLevel(getVillagerData().level() + 1));
    updateTrades(level);
  }
  
  protected Component getTypeName() {
    return getVillagerData().profession().value().name();
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 12) {
      addParticlesAroundSelf(ParticleTypes.HEART);
    } else if (id == 13) {
      addParticlesAroundSelf(ParticleTypes.ANGRY_VILLAGER);
    } else if (id == 14) {
      addParticlesAroundSelf(ParticleTypes.HAPPY_VILLAGER);
    } else if (id == 42) {
      addParticlesAroundSelf(ParticleTypes.SPLASH);
    } else {
      super.handleEntityEvent(id);
    } 
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    if (spawnReason == EntitySpawnReason.BREEDING)
      setVillagerData(getVillagerData().withProfession(level.registryAccess(), VillagerProfession.NONE)); 
    if (!this.entityData.get(DATA_VILLAGER_DATA_FINALIZED)) {
      setVillagerData(getVillagerData().withType(level.registryAccess(), VillagerType.byBiome(level.getBiome(blockPosition()))));
      this.entityData.set(DATA_VILLAGER_DATA_FINALIZED, Boolean.valueOf(true));
    } 
    if (spawnReason == EntitySpawnReason.STRUCTURE)
      this.assignProfessionWhenSpawned = true; 
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public Villager getBreedOffspring(ServerLevel level, AgeableMob partner) {
    Holder<VillagerType> type;
    double biomeRoll = this.random.nextDouble();
    if (biomeRoll < 0.5D) {
      type = level.registryAccess().getOrThrow(VillagerType.byBiome(level.getBiome(blockPosition())));
    } else if (biomeRoll < 0.75D) {
      type = getVillagerData().type();
    } else {
      type = ((Villager)partner).getVillagerData().type();
    } 
    return new Villager(EntityTypes.VILLAGER, level, type);
  }
  
  public void thunderHit(ServerLevel level, LightningBolt lightningBolt) {
    if (level.getDifficulty() != Difficulty.PEACEFUL) {
      LOGGER.info("Villager {} was struck by lightning {}.", this, lightningBolt);
      Witch witch = convertTo(EntityTypes.WITCH, ConversionParams.single(this, false, false), w -> {
            w.finalizeSpawn(level, level.getCurrentDifficultyAt(w.blockPosition()), EntitySpawnReason.CONVERSION, null);
            w.setPersistenceRequired();
            releaseAllPois();
          });
      if (witch == null)
        super.thunderHit(level, lightningBolt); 
    } else {
      super.thunderHit(level, lightningBolt);
    } 
  }
  
  protected void pickUpItem(ServerLevel level, ItemEntity entity) {
    InventoryCarrier.pickUpItem(level, this, this, entity);
  }
  
  public boolean wantsToPickUp(ServerLevel level, ItemStack itemStack) {
    Item item = itemStack.getItem();
    return ((itemStack.is(ItemTags.VILLAGER_PICKS_UP) || getVillagerData().profession().value().requestedItems().contains(item)) && getInventory().canAddItem(itemStack));
  }
  
  public boolean hasExcessFood() {
    return (countFoodPointsInInventory() >= 24);
  }
  
  public boolean wantsMoreFood() {
    return (countFoodPointsInInventory() < 12);
  }
  
  private int countFoodPointsInInventory() {
    SimpleContainer inventory = getInventory();
    return FOOD_POINTS.entrySet().stream().mapToInt(entry -> inventory.countItem((Item)entry.getKey()) * (Integer)entry.getValue()).sum();
  }
  
  public boolean hasFarmSeeds() {
    return getInventory().hasAnyMatching(item -> item.is(ItemTags.VILLAGER_PLANTABLE_SEEDS));
  }
  
  protected void updateTrades(ServerLevel level) {
    VillagerData data = getVillagerData();
    VillagerProfession profession = data.profession().value();
    ResourceKey<TradeSet> trades = profession.getTrades(data.level());
    if (trades == null)
      return; 
    addOffersFromTradeSet(level, getOffers(), trades);
    if (SharedConstants.DEBUG_UNLOCK_ALL_TRADES && data.level() < 5)
      increaseMerchantCareer(level); 
  }
  
  public void gossip(ServerLevel level, Villager target, long timestamp) {
    if ((timestamp >= this.lastGossipTime && timestamp < this.lastGossipTime + 1200L) || (timestamp >= target.lastGossipTime && timestamp < target.lastGossipTime + 1200L))
      return; 
    this.gossips.transferFrom(target.gossips, this.random, 10);
    this.lastGossipTime = timestamp;
    target.lastGossipTime = timestamp;
    spawnGolemIfNeeded(level, timestamp, 5);
  }
  
  private void maybeDecayGossip() {
    long timestamp = level().getGameTime();
    if (this.lastGossipDecayTime == 0L) {
      this.lastGossipDecayTime = timestamp;
      return;
    } 
    if (timestamp < this.lastGossipDecayTime + 24000L)
      return; 
    this.gossips.decay();
    this.lastGossipDecayTime = timestamp;
  }
  
  public void spawnGolemIfNeeded(ServerLevel level, long timestamp, int villagersNeededToAgree) {
    if (!wantsToSpawnGolem(timestamp))
      return; 
    AABB villagerSearchBox = getBoundingBox().inflate(10.0D, 10.0D, 10.0D);
    List<Villager> nearbyVillagers = level.getEntitiesOfClass(Villager.class, villagerSearchBox);
    List<Villager> nearbyVillagersThatWantAGolem = nearbyVillagers.stream()
      .filter(villager -> villager.wantsToSpawnGolem(timestamp))
      .limit(5L)
      .toList();
    if (nearbyVillagersThatWantAGolem.size() < villagersNeededToAgree)
      return; 
    if (SpawnUtil.<IronGolem>trySpawnMob(EntityTypes.IRON_GOLEM, EntitySpawnReason.MOB_SUMMONED, level, blockPosition(), 10, 8, 6, SpawnUtil.Strategy.LEGACY_IRON_GOLEM, false).isEmpty())
      return; 
    nearbyVillagers.forEach(GolemSensor::golemDetected);
  }
  
  public boolean wantsToSpawnGolem(long timestamp) {
    if (!golemSpawnConditionsMet(level().getGameTime()))
      return false; 
    return !this.brain.hasMemoryValue(MemoryModuleType.GOLEM_DETECTED_RECENTLY);
  }
  
  public void onReputationEventFrom(ReputationEventType type, Entity source) {
    if (type == ReputationEventType.ZOMBIE_VILLAGER_CURED) {
      this.gossips.add(source.getUUID(), GossipType.MAJOR_POSITIVE, 20);
      this.gossips.add(source.getUUID(), GossipType.MINOR_POSITIVE, 25);
    } else if (type == ReputationEventType.TRADE) {
      this.gossips.add(source.getUUID(), GossipType.TRADING, 2);
    } else if (type == ReputationEventType.VILLAGER_HURT) {
      this.gossips.add(source.getUUID(), GossipType.MINOR_NEGATIVE, 25);
    } else if (type == ReputationEventType.VILLAGER_KILLED) {
      this.gossips.add(source.getUUID(), GossipType.MAJOR_NEGATIVE, 25);
    } 
  }
  
  public int getVillagerXp() {
    return this.villagerXp;
  }
  
  public void setVillagerXp(int value) {
    this.villagerXp = value;
  }
  
  private void resetNumberOfRestocks() {
    catchUpDemand();
    this.numberOfRestocksToday = 0;
  }
  
  public GossipContainer getGossips() {
    return this.gossips;
  }
  
  public void setGossips(GossipContainer gossips) {
    this.gossips.putAll(gossips);
  }
  
  public void stopSleeping() {
    super.stopSleeping();
    this.brain.setMemory(MemoryModuleType.LAST_WOKEN, Long.valueOf(level().getGameTime()));
  }
  
  private boolean golemSpawnConditionsMet(long gameTime) {
    Optional<Long> sleepMemory = this.brain.getMemory(MemoryModuleType.LAST_SLEPT);
    return sleepMemory.filter(aLong -> (gameTime - aLong < 24000L)).isPresent();
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.VILLAGER_VARIANT)
      return castComponentValue(type, getVillagerData().type()); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.VILLAGER_VARIANT);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.VILLAGER_VARIANT) {
      Holder<VillagerType> variant = Villager.<Holder<VillagerType>>castComponentValue(DataComponents.VILLAGER_VARIANT, value);
      setVillagerData(getVillagerData().withType(variant));
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
}
