package net.minecraft.world.entity.npc.wanderingtrader;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.InteractGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.UseItemGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.monster.illager.Evoker;
import net.minecraft.world.entity.monster.illager.Illusioner;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.monster.illager.Vindicator;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.TradeSets;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class WanderingTrader extends AbstractVillager implements Consumable.OverrideConsumeSound {
  private static final int DEFAULT_DESPAWN_DELAY = 0;
  
  private BlockPos wanderTarget;
  
  private int despawnDelay = 0;
  
  public WanderingTrader(EntityType<? extends WanderingTrader> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(0, new FloatGoal(this));
    this.goalSelector.addGoal(0, new UseItemGoal(this, PotionContents.createItemStack(Items.POTION, Potions.INVISIBILITY), SoundEvents.WANDERING_TRADER_DISAPPEARED, e -> (level().isDarkOutside() && !e.isInvisible())));
    this.goalSelector.addGoal(0, new UseItemGoal(this, new ItemStack(Items.MILK_BUCKET), SoundEvents.WANDERING_TRADER_REAPPEARED, e -> (level().isBrightOutside() && e.isInvisible())));
    this.goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
    this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Zombie.class, 8.0F, 0.5D, 0.5D));
    this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Evoker.class, 12.0F, 0.5D, 0.5D));
    this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Vindicator.class, 8.0F, 0.5D, 0.5D));
    this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Vex.class, 8.0F, 0.5D, 0.5D));
    this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Pillager.class, 15.0F, 0.5D, 0.5D));
    this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Illusioner.class, 12.0F, 0.5D, 0.5D));
    this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Zoglin.class, 10.0F, 0.5D, 0.5D));
    this.goalSelector.addGoal(1, new PanicGoal(this, 0.5D));
    this.goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
    this.goalSelector.addGoal(2, new WanderToPositionGoal(this, 2.0D, 0.35D));
    this.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.35D));
    this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.35D));
    this.goalSelector.addGoal(9, new InteractGoal(this, Player.class, 3.0F, 1.0F));
    this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0F));
  }
  
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    return null;
  }
  
  public boolean showProgressBar() {
    return false;
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    if (!itemStack.is(Items.VILLAGER_SPAWN_EGG) && isAlive() && !isTrading() && !isBaby()) {
      if (hand == InteractionHand.MAIN_HAND)
        player.awardStat(Stats.TALKED_TO_VILLAGER); 
      if (!level().isClientSide()) {
        if (getOffers().isEmpty())
          return InteractionResult.CONSUME; 
        setTradingPlayer(player);
        openTradingScreen(player, getDisplayName(), 1);
      } 
      return InteractionResult.SUCCESS;
    } 
    return super.mobInteract(player, hand);
  }
  
  protected void updateTrades(ServerLevel level) {
    MerchantOffers offers = getOffers();
    addOffersFromTradeSet(level, offers, TradeSets.WANDERING_TRADER_BUYING);
    addOffersFromTradeSet(level, offers, TradeSets.WANDERING_TRADER_UNCOMMON);
    addOffersFromTradeSet(level, offers, TradeSets.WANDERING_TRADER_COMMON);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putInt("DespawnDelay", this.despawnDelay);
    output.storeNullable("wander_target", BlockPos.CODEC, this.wanderTarget);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.despawnDelay = input.getIntOr("DespawnDelay", 0);
    this.wanderTarget = input.<BlockPos>read("wander_target", BlockPos.CODEC).orElse(null);
    setAge(Math.max(0, getAge()));
  }
  
  public boolean removeWhenFarAway(double distSqr) {
    return false;
  }
  
  protected void rewardTradeXp(MerchantOffer offer) {
    if (offer.shouldRewardExp()) {
      int popXp = 3 + this.random.nextInt(4);
      level().addFreshEntity(new ExperienceOrb(level(), getX(), getY() + 0.5D, getZ(), popXp));
    } 
  }
  
  protected SoundEvent getAmbientSound() {
    if (isTrading())
      return SoundEvents.WANDERING_TRADER_TRADE; 
    return SoundEvents.WANDERING_TRADER_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.WANDERING_TRADER_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.WANDERING_TRADER_DEATH;
  }
  
  public SoundEvent getConsumeSound(ItemStack itemStack) {
    if (itemStack.is(Items.MILK_BUCKET))
      return SoundEvents.WANDERING_TRADER_DRINK_MILK; 
    return SoundEvents.WANDERING_TRADER_DRINK_POTION;
  }
  
  protected SoundEvent getTradeUpdatedSound(boolean validTrade) {
    return validTrade ? SoundEvents.WANDERING_TRADER_YES : SoundEvents.WANDERING_TRADER_NO;
  }
  
  public SoundEvent getNotifyTradeSound() {
    return SoundEvents.WANDERING_TRADER_YES;
  }
  
  public void setDespawnDelay(int despawnDelay) {
    this.despawnDelay = despawnDelay;
  }
  
  public int getDespawnDelay() {
    return this.despawnDelay;
  }
  
  public void aiStep() {
    super.aiStep();
    if (!level().isClientSide())
      maybeDespawn(); 
  }
  
  private void maybeDespawn() {
    if (this.despawnDelay > 0 && !isTrading() && --this.despawnDelay == 0)
      discard(); 
  }
  
  public void setWanderTarget(BlockPos pos) {
    this.wanderTarget = pos;
  }
  
  private BlockPos getWanderTarget() {
    return this.wanderTarget;
  }
  
  private class WanderToPositionGoal extends Goal {
    private final WanderingTrader trader;
    
    private final double stopDistance;
    
    private final double speedModifier;
    
    public WanderToPositionGoal(WanderingTrader trader, double stopDistance, double speedModifier) {
      this.trader = trader;
      this.stopDistance = stopDistance;
      this.speedModifier = speedModifier;
      setFlags(EnumSet.of(Goal.Flag.MOVE));
    }
    
    public void stop() {
      this.trader.setWanderTarget(null);
      WanderingTrader.this.navigation.stop();
    }
    
    public boolean canUse() {
      BlockPos wanderPosition = this.trader.getWanderTarget();
      return (wanderPosition != null && isTooFarAway(wanderPosition, this.stopDistance));
    }
    
    public void tick() {
      BlockPos wanderPosition = this.trader.getWanderTarget();
      if (wanderPosition != null && WanderingTrader.this.navigation.isDone())
        if (isTooFarAway(wanderPosition, 10.0D)) {
          Vec3 dir = new Vec3((double)wanderPosition.getX() - this.trader.getX(), (double)wanderPosition.getY() - this.trader.getY(), (double)wanderPosition.getZ() - this.trader.getZ()).normalize();
          Vec3 targetPos = dir.scale(10.0D).add(this.trader.getX(), this.trader.getY(), this.trader.getZ());
          WanderingTrader.this.navigation.moveTo(targetPos.x, targetPos.y, targetPos.z, this.speedModifier);
        } else {
          WanderingTrader.this.navigation.moveTo((double)wanderPosition.getX(), (double)wanderPosition.getY(), (double)wanderPosition.getZ(), this.speedModifier);
        }  
    }
    
    private boolean isTooFarAway(BlockPos pos, double distance) {
      return !pos.closerToCenterThan(this.trader.position(), distance);
    }
  }
}
