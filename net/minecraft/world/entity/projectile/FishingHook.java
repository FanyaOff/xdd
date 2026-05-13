package net.minecraft.world.entity.projectile;

import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Collection;
import java.util.Collections;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public class FishingHook extends Projectile {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private final RandomSource syncronizedRandom = RandomSource.create();
  
  private boolean biting;
  
  private int outOfWaterTime;
  
  private static final int MAX_OUT_OF_WATER_TIME = 10;
  
  private enum FishHookState {
    FLYING, HOOKED_IN_ENTITY, BOBBING;
  }
  
  private static final EntityDataAccessor<Integer> DATA_HOOKED_ENTITY = SynchedEntityData.defineId(FishingHook.class, EntityDataSerializers.INT);
  
  private static final EntityDataAccessor<Boolean> DATA_BITING = SynchedEntityData.defineId(FishingHook.class, EntityDataSerializers.BOOLEAN);
  
  private int life;
  
  private int nibble;
  
  private int timeUntilLured;
  
  private int timeUntilHooked;
  
  private float fishAngle;
  
  private boolean openWater = true;
  
  private Entity hookedIn;
  
  private FishHookState currentState = FishHookState.FLYING;
  
  private final int luck;
  
  private final int lureSpeed;
  
  private final InterpolationHandler interpolationHandler = new InterpolationHandler(this);
  
  private FishingHook(EntityType<? extends FishingHook> type, Level level, int luck, int lureSpeed) {
    super((EntityType)type, level);
    this.luck = Math.max(0, luck);
    this.lureSpeed = Math.max(0, lureSpeed);
  }
  
  public FishingHook(EntityType<? extends FishingHook> type, Level level) {
    this(type, level, 0, 0);
  }
  
  public FishingHook(Player player, Level level, int luck, int lureSpeed) {
    this(EntityTypes.FISHING_BOBBER, level, luck, lureSpeed);
    setOwner(player);
    float xRot1 = player.getXRot();
    float yRot1 = player.getYRot();
    float yCos = Mth.cos((double)(-yRot1 * 0.017453292F - 3.1415927F));
    float ySin = Mth.sin((double)(-yRot1 * 0.017453292F - 3.1415927F));
    float xCos = -Mth.cos((double)(-xRot1 * 0.017453292F));
    float xSin = Mth.sin((double)(-xRot1 * 0.017453292F));
    double x1 = player.getX() - (double)ySin * 0.3D;
    double y1 = player.getEyeY();
    double z1 = player.getZ() - (double)yCos * 0.3D;
    snapTo(x1, y1, z1, yRot1, xRot1);
    Vec3 newMovement = new Vec3((double)-ySin, 
        
        (double)Mth.clamp(-(xSin / xCos), -5.0F, 5.0F), (double)-yCos);
    double dist = newMovement.length();
    newMovement = newMovement.multiply(0.6D / dist + 
        this.random.triangle(0.5D, 0.0103365D), 0.6D / dist + 
        this.random.triangle(0.5D, 0.0103365D), 0.6D / dist + 
        this.random.triangle(0.5D, 0.0103365D));
    setDeltaMovement(newMovement);
    setYRot((float)(Mth.atan2(newMovement.x, newMovement.z) * 57.2957763671875D));
    setXRot((float)(Mth.atan2(newMovement.y, newMovement.horizontalDistance()) * 57.2957763671875D));
    this.yRotO = getYRot();
    this.xRotO = getXRot();
  }
  
  public InterpolationHandler getInterpolation() {
    return this.interpolationHandler;
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    entityData.define(DATA_HOOKED_ENTITY, Integer.valueOf(0));
    entityData.define(DATA_BITING, Boolean.valueOf(false));
  }
  
  protected boolean shouldBounceOnWorldBorder() {
    return true;
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (DATA_HOOKED_ENTITY.equals(accessor)) {
      int id = getEntityData().get(DATA_HOOKED_ENTITY);
      this.hookedIn = (id > 0) ? level().getEntity(id - 1) : null;
    } 
    if (DATA_BITING.equals(accessor)) {
      this.biting = getEntityData().get(DATA_BITING);
      if (this.biting)
        setDeltaMovement((getDeltaMovement()).x, (double)(-0.4F * Mth.nextFloat(this.syncronizedRandom, 0.6F, 1.0F)), (getDeltaMovement()).z); 
    } 
    super.onSyncedDataUpdated(accessor);
  }
  
  public boolean shouldRenderAtSqrDistance(double distance) {
    double size = 64.0D;
    return (distance < 4096.0D);
  }
  
  public void tick() {
    this.syncronizedRandom.setSeed(getUUID().getLeastSignificantBits() ^ level().getGameTime());
    getInterpolation().interpolate();
    super.tick();
    Player owner = getPlayerOwner();
    if (owner == null) {
      discard();
      return;
    } 
    if (!level().isClientSide() && 
      shouldStopFishing(owner))
      return; 
    if (onGround()) {
      this.life++;
      if (this.life >= 1200) {
        discard();
        return;
      } 
    } else {
      this.life = 0;
    } 
    float liquidHeight = 0.0F;
    BlockPos blockPos = blockPosition();
    FluidState fluidState = level().getFluidState(blockPos);
    if (fluidState.is(FluidTags.WATER))
      liquidHeight = fluidState.getHeight(level(), blockPos); 
    boolean isInWater = (liquidHeight > 0.0F);
    if (this.currentState == FishHookState.FLYING) {
      if (this.hookedIn != null) {
        setDeltaMovement(Vec3.ZERO);
        this.currentState = FishHookState.HOOKED_IN_ENTITY;
        return;
      } 
      if (isInWater) {
        setDeltaMovement(getDeltaMovement().multiply(0.3D, 0.2D, 0.3D));
        this.currentState = FishHookState.BOBBING;
        return;
      } 
      checkCollision();
    } else {
      if (this.currentState == FishHookState.HOOKED_IN_ENTITY) {
        if (this.hookedIn != null)
          if (this.hookedIn.isRemoved() || !this.hookedIn.canInteractWithLevel() || this.hookedIn.level().dimension() != level().dimension()) {
            setHookedEntity(null);
            this.currentState = FishHookState.FLYING;
          } else {
            setPos(this.hookedIn.getX(), this.hookedIn.getY(0.8D), this.hookedIn.getZ());
          }  
        return;
      } 
      if (this.currentState == FishHookState.BOBBING) {
        Vec3 movement = getDeltaMovement();
        double force = getY() + movement.y - (double)blockPos.getY() - (double)liquidHeight;
        if (Math.abs(force) < 0.01D)
          force += Math.signum(force) * 0.1D; 
        setDeltaMovement(movement.x * 0.9D, movement.y - force * 

            
            (double)this.random.nextFloat() * 0.2D, movement.z * 0.9D);
        if (this.nibble > 0 || this.timeUntilHooked > 0) {
          this.openWater = (this.openWater && this.outOfWaterTime < 10 && calculateOpenWater(blockPos));
        } else {
          this.openWater = true;
        } 
        if (isInWater) {
          this.outOfWaterTime = Math.max(0, this.outOfWaterTime - 1);
          if (this.biting)
            setDeltaMovement(getDeltaMovement().add(0.0D, -0.1D * (double)this.syncronizedRandom.nextFloat() * (double)this.syncronizedRandom.nextFloat(), 0.0D)); 
          if (!level().isClientSide())
            catchingFish(blockPos); 
        } else {
          this.outOfWaterTime = Math.min(10, this.outOfWaterTime + 1);
        } 
      } 
    } 
    if (!fluidState.is(FluidTags.WATER) && !onGround() && this.hookedIn == null)
      setDeltaMovement(getDeltaMovement().add(0.0D, -0.03D, 0.0D)); 
    move(MoverType.SELF, getDeltaMovement());
    applyEffectsFromBlocks();
    updateRotation();
    if (this.currentState == FishHookState.FLYING && (
      onGround() || this.horizontalCollision))
      setDeltaMovement(Vec3.ZERO); 
    double inertia = 0.92D;
    setDeltaMovement(getDeltaMovement().scale(0.92D));
    reapplyPosition();
  }
  
  private boolean shouldStopFishing(Player owner) {
    if (owner.canInteractWithLevel()) {
      ItemStack selectedItem = owner.getMainHandItem();
      ItemStack selectedItemOffHand = owner.getOffhandItem();
      boolean mainHandIsFishing = selectedItem.is(Items.FISHING_ROD);
      boolean offHandIsFishing = selectedItemOffHand.is(Items.FISHING_ROD);
      if ((mainHandIsFishing || offHandIsFishing) && distanceToSqr(owner) <= 1024.0D)
        return false; 
    } 
    discard();
    return true;
  }
  
  private void checkCollision() {
    HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
    hitTargetOrDeflectSelf(hitResult);
  }
  
  protected boolean canHitEntity(Entity entity) {
    return (super.canHitEntity(entity) || (entity.isAlive() && entity instanceof ItemEntity));
  }
  
  protected void onHitEntity(EntityHitResult hitResult) {
    super.onHitEntity(hitResult);
    if (!level().isClientSide())
      setHookedEntity(hitResult.getEntity()); 
  }
  
  protected void onHitBlock(BlockHitResult hitResult) {
    super.onHitBlock(hitResult);
    setDeltaMovement(getDeltaMovement().normalize().scale(hitResult.distanceTo(this)));
  }
  
  private void setHookedEntity(Entity hookedIn) {
    this.hookedIn = hookedIn;
    getEntityData().set(DATA_HOOKED_ENTITY, Integer.valueOf((hookedIn == null) ? 0 : (hookedIn.getId() + 1)));
  }
  
  private void catchingFish(BlockPos blockPos) {
    ServerLevel serverLevel = (ServerLevel)level();
    int fishingSpeed = 1;
    BlockPos above = blockPos.above();
    if (this.random.nextFloat() < 0.25F && level().isRainingAt(above))
      fishingSpeed++; 
    if (this.random.nextFloat() < 0.5F && !level().canSeeSky(above))
      fishingSpeed--; 
    if (this.nibble > 0) {
      this.nibble--;
      if (this.nibble <= 0) {
        this.timeUntilLured = 0;
        this.timeUntilHooked = 0;
        getEntityData().set(DATA_BITING, Boolean.valueOf(false));
      } 
    } else if (this.timeUntilHooked > 0) {
      this.timeUntilHooked -= fishingSpeed;
      if (this.timeUntilHooked > 0) {
        this.fishAngle += (float)this.random.triangle(0.0D, 9.188D);
        float angle = this.fishAngle * 0.017453292F;
        float angleSin = Mth.sin((double)angle);
        float angleCos = Mth.cos((double)angle);
        double fishX = getX() + (double)(angleSin * (float)this.timeUntilHooked * 0.1F);
        double fishY = (double)((float)Mth.floor(getY()) + 1.0F);
        double fishZ = getZ() + (double)(angleCos * (float)this.timeUntilHooked * 0.1F);
        BlockState splashBlockState = serverLevel.getBlockState(BlockPos.containing(fishX, fishY - 1.0D, fishZ));
        if (splashBlockState.is(Blocks.WATER)) {
          if (this.random.nextFloat() < 0.15F)
            serverLevel.sendParticles(ParticleTypes.BUBBLE, fishX, fishY - 0.10000000149011612D, fishZ, 1, (double)angleSin, 0.1D, (double)angleCos, 0.0D); 
          float particleXMovement = angleSin * 0.04F;
          float particleZMovement = angleCos * 0.04F;
          serverLevel.sendParticles(ParticleTypes.FISHING, fishX, fishY, fishZ, 0, (double)particleZMovement, 0.01D, (double)-particleXMovement, 1.0D);
          serverLevel.sendParticles(ParticleTypes.FISHING, fishX, fishY, fishZ, 0, (double)-particleZMovement, 0.01D, (double)particleXMovement, 1.0D);
        } 
      } else {
        playSound(SoundEvents.FISHING_BOBBER_SPLASH, 0.25F, 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.4F);
        double y = getY() + 0.5D;
        serverLevel.sendParticles(ParticleTypes.BUBBLE, getX(), y, getZ(), (int)(1.0F + getBbWidth() * 20.0F), (double)getBbWidth(), 0.0D, (double)getBbWidth(), 0.20000000298023224D);
        serverLevel.sendParticles(ParticleTypes.FISHING, getX(), y, getZ(), (int)(1.0F + getBbWidth() * 20.0F), (double)getBbWidth(), 0.0D, (double)getBbWidth(), 0.20000000298023224D);
        this.nibble = Mth.nextInt(this.random, 20, 40);
        getEntityData().set(DATA_BITING, Boolean.valueOf(true));
      } 
    } else if (this.timeUntilLured > 0) {
      this.timeUntilLured -= fishingSpeed;
      float teaseChance = 0.15F;
      if (this.timeUntilLured < 20) {
        teaseChance += (float)(20 - this.timeUntilLured) * 0.05F;
      } else if (this.timeUntilLured < 40) {
        teaseChance += (float)(40 - this.timeUntilLured) * 0.02F;
      } else if (this.timeUntilLured < 60) {
        teaseChance += (float)(60 - this.timeUntilLured) * 0.01F;
      } 
      if (this.random.nextFloat() < teaseChance) {
        float angle = Mth.nextFloat(this.random, 0.0F, 360.0F) * 0.017453292F;
        float dist = Mth.nextFloat(this.random, 25.0F, 60.0F);
        double fishX = getX() + (double)(Mth.sin((double)angle) * dist) * 0.1D;
        double fishY = (double)((float)Mth.floor(getY()) + 1.0F);
        double fishZ = getZ() + (double)(Mth.cos((double)angle) * dist) * 0.1D;
        BlockState splashBlockState = serverLevel.getBlockState(BlockPos.containing(fishX, fishY - 1.0D, fishZ));
        if (splashBlockState.is(Blocks.WATER))
          serverLevel.sendParticles(ParticleTypes.SPLASH, fishX, fishY, fishZ, 2 + this.random.nextInt(2), 0.10000000149011612D, 0.0D, 0.10000000149011612D, 0.0D); 
      } 
      if (this.timeUntilLured <= 0) {
        this.fishAngle = Mth.nextFloat(this.random, 0.0F, 360.0F);
        this.timeUntilHooked = Mth.nextInt(this.random, 20, 80);
      } 
    } else {
      this.timeUntilLured = Mth.nextInt(this.random, 100, 600);
      this.timeUntilLured -= this.lureSpeed;
    } 
  }
  
  private enum OpenWaterType {
    ABOVE_WATER, INSIDE_WATER, INVALID;
  }
  
  private boolean calculateOpenWater(BlockPos blockPos) {
    OpenWaterType previousLayer = OpenWaterType.INVALID;
    for (int y = -1; y <= 2; y++) {
      OpenWaterType layer = getOpenWaterTypeForArea(blockPos.offset(-2, y, -2), blockPos.offset(2, y, 2));
      switch (layer.ordinal()) {
        case 2:
          return false;
        case 0:
          if (previousLayer == OpenWaterType.INVALID)
            return false; 
          break;
        case 1:
          if (previousLayer == OpenWaterType.ABOVE_WATER)
            return false; 
          break;
      } 
      previousLayer = layer;
    } 
    return true;
  }
  
  private OpenWaterType getOpenWaterTypeForArea(BlockPos from, BlockPos to) {
    return BlockPos.betweenClosedStream(from, to).<OpenWaterType>map(this::getOpenWaterTypeForBlock).reduce((a, b) -> (a == b) ? a : OpenWaterType.INVALID).orElse(OpenWaterType.INVALID);
  }
  
  private OpenWaterType getOpenWaterTypeForBlock(BlockPos pos) {
    BlockState state = level().getBlockState(pos);
    if (state.isAir() || state.is(Blocks.LILY_PAD))
      return OpenWaterType.ABOVE_WATER; 
    FluidState fluidState = state.getFluidState();
    if (fluidState.is(FluidTags.WATER) && fluidState.isSource() && state.getCollisionShape(level(), pos).isEmpty())
      return OpenWaterType.INSIDE_WATER; 
    return OpenWaterType.INVALID;
  }
  
  public boolean isOpenWaterFishing() {
    return this.openWater;
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {}
  
  protected void readAdditionalSaveData(ValueInput input) {}
  
  public int retrieve(ItemStack rod) {
    Player owner = getPlayerOwner();
    if (level().isClientSide() || owner == null || shouldStopFishing(owner))
      return 0; 
    int dmg = 0;
    if (this.hookedIn != null) {
      pullEntity(this.hookedIn);
      CriteriaTriggers.FISHING_ROD_HOOKED.trigger((ServerPlayer)owner, rod, this, Collections.emptyList());
      level().broadcastEntityEvent(this, (byte)31);
      dmg = (this.hookedIn instanceof ItemEntity) ? 3 : 5;
    } else if (this.nibble > 0) {
      LootParams params = new LootParams.Builder((ServerLevel)level())
        .<Vec3>withParameter(LootContextParams.ORIGIN, position())
        .<ItemInstance>withParameter(LootContextParams.TOOL, rod)
        .<Entity>withParameter(LootContextParams.THIS_ENTITY, this)
        .withLuck((float)this.luck + owner.getLuck())
        .create(LootContextParamSets.FISHING);
      LootTable lootTable = level().getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING);
      ObjectArrayList<ItemStack> objectArrayList = lootTable.getRandomItems(params);
      CriteriaTriggers.FISHING_ROD_HOOKED.trigger((ServerPlayer)owner, rod, this, (Collection<ItemStack>)objectArrayList);
      for (ItemStack itemStack : objectArrayList) {
        ItemEntity entity = new ItemEntity(level(), getX(), getY(), getZ(), itemStack);
        double xa = owner.getX() - getX();
        double ya = owner.getY() - getY();
        double za = owner.getZ() - getZ();
        double speed = 0.1D;
        entity.setDeltaMovement(xa * 0.1D, ya * 0.1D + 
            
            Math.sqrt(Math.sqrt(xa * xa + ya * ya + za * za)) * 0.08D, za * 0.1D);
        level().addFreshEntity(entity);
        owner.level().addFreshEntity(new ExperienceOrb(owner.level(), owner.getX(), owner.getY() + 0.5D, owner.getZ() + 0.5D, this.random.nextInt(6) + 1));
        if (itemStack.is(ItemTags.FISHES))
          owner.awardStat(Stats.FISH_CAUGHT, 1); 
      } 
      dmg = 1;
    } 
    if (onGround())
      dmg = 2; 
    discard();
    return dmg;
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 31 && 
      level().isClientSide()) {
      Entity entity = this.hookedIn;
      if (entity instanceof Player) {
        Player player = (Player)entity;
        if (player.isLocalPlayer())
          pullEntity(this.hookedIn); 
      } 
    } 
    super.handleEntityEvent(id);
  }
  
  protected void pullEntity(Entity entity) {
    Entity owner = getOwner();
    if (owner == null)
      return; 
    Vec3 delta = new Vec3(
        owner.getX() - getX(), 
        owner.getY() - getY(), 
        owner.getZ() - getZ())
      .scale(0.1D);
    entity.setDeltaMovement(entity.getDeltaMovement().add(delta));
  }
  
  protected Entity.MovementEmission getMovementEmission() {
    return Entity.MovementEmission.NONE;
  }
  
  public void remove(Entity.RemovalReason reason) {
    updateOwnerInfo(null);
    super.remove(reason);
  }
  
  public void onClientRemoval() {
    updateOwnerInfo(null);
  }
  
  public void setOwner(Entity owner) {
    super.setOwner(owner);
    updateOwnerInfo(this);
  }
  
  private void updateOwnerInfo(FishingHook hook) {
    Player owner = getPlayerOwner();
    if (owner != null)
      owner.fishing = hook; 
  }
  
  public Player getPlayerOwner() {
    Entity owner = getOwner();
    Player player = (Player)owner;
    return (owner instanceof Player) ? player : null;
  }
  
  public Entity getHookedIn() {
    return this.hookedIn;
  }
  
  public boolean canUsePortal(boolean ignorePassenger) {
    return false;
  }
  
  public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
    Entity owner = getOwner();
    return new ClientboundAddEntityPacket(this, serverEntity, (owner == null) ? getId() : owner.getId());
  }
  
  public void recreateFromPacket(ClientboundAddEntityPacket packet) {
    super.recreateFromPacket(packet);
    if (getPlayerOwner() == null) {
      int ownerId = packet.getData();
      LOGGER.error("Failed to recreate fishing hook on client. {} (id: {}) is not a valid owner.", level().getEntity(ownerId), Integer.valueOf(ownerId));
      discard();
    } 
  }
}
