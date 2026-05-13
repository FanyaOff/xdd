package net.minecraft.world.entity.item;

import com.mojang.logging.LogUtils;
import java.util.function.Predicate;
import net.minecraft.CrashReportCategory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public class FallingBlockEntity extends Entity {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final BlockState DEFAULT_BLOCK_STATE = Blocks.SAND.defaultBlockState();
  
  private static final int DEFAULT_TIME = 0;
  
  private static final float DEFAULT_FALL_DAMAGE_PER_DISTANCE = 0.0F;
  
  private static final int DEFAULT_MAX_FALL_DAMAGE = 40;
  
  private static final boolean DEFAULT_DROP_ITEM = true;
  
  private static final boolean DEFAULT_CANCEL_DROP = false;
  
  private BlockState blockState = DEFAULT_BLOCK_STATE;
  
  public int time = 0;
  
  public boolean dropItem = true;
  
  private boolean cancelDrop = false;
  
  private boolean hurtEntities;
  
  private int fallDamageMax = 40;
  
  private float fallDamagePerDistance = 0.0F;
  
  public CompoundTag blockData;
  
  public boolean forceTickAfterTeleportToDuplicate;
  
  protected static final EntityDataAccessor<BlockPos> DATA_START_POS = SynchedEntityData.defineId(FallingBlockEntity.class, EntityDataSerializers.BLOCK_POS);
  
  public FallingBlockEntity(EntityType<? extends FallingBlockEntity> type, Level level) {
    super(type, level);
  }
  
  private FallingBlockEntity(Level level, double x, double y, double z, BlockState blockState) {
    this(EntityTypes.FALLING_BLOCK, level);
    this.blockState = blockState;
    this.blocksBuilding = true;
    setPos(x, y, z);
    setDeltaMovement(Vec3.ZERO);
    this.xo = x;
    this.yo = y;
    this.zo = z;
    setStartPos(blockPosition());
  }
  
  public static FallingBlockEntity fall(Level level, BlockPos pos, BlockState state) {
    FallingBlockEntity entity = new FallingBlockEntity(level, (double)pos.getX() + 0.5D, (double)pos.getY(), (double)pos.getZ() + 0.5D, state.hasProperty(BlockStateProperties.WATERLOGGED) ? state.setValue(BlockStateProperties.WATERLOGGED, Boolean.valueOf(false)) : state);
    level.setBlock(pos, state.getFluidState().createLegacyBlock(), 3);
    level.addFreshEntity(entity);
    return entity;
  }
  
  public boolean isAttackable() {
    return false;
  }
  
  public final boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    if (!isInvulnerableToBase(source))
      markHurt(); 
    return false;
  }
  
  public void setStartPos(BlockPos pos) {
    this.entityData.set(DATA_START_POS, pos);
  }
  
  public BlockPos getStartPos() {
    return this.entityData.<BlockPos>get(DATA_START_POS);
  }
  
  protected Entity.MovementEmission getMovementEmission() {
    return Entity.MovementEmission.NONE;
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    entityData.define(DATA_START_POS, BlockPos.ZERO);
  }
  
  public boolean isPickable() {
    return !isRemoved();
  }
  
  protected double getDefaultGravity() {
    return 0.04D;
  }
  
  public void tick() {
    if (this.blockState.isAir()) {
      discard();
      return;
    } 
    Block block = this.blockState.getBlock();
    this.time++;
    applyGravity();
    move(MoverType.SELF, getDeltaMovement());
    applyEffectsFromBlocks();
    handlePortal();
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (isAlive() || this.forceTickAfterTeleportToDuplicate) {
        BlockPos pos = blockPosition();
        boolean isConcrete = this.blockState.getBlock() instanceof net.minecraft.world.level.block.ConcretePowderBlock;
        boolean isStuckInWater = (isConcrete && level().getFluidState(pos).is(FluidTags.WATER));
        double moveVec = getDeltaMovement().lengthSqr();
        if (isConcrete && moveVec > 1.0D) {
          BlockHitResult clip = level().clip(new ClipContext(new Vec3(this.xo, this.yo, this.zo), position(), ClipContext.Block.COLLIDER, ClipContext.Fluid.SOURCE_ONLY, this));
          if (clip.getType() != HitResult.Type.MISS && level().getFluidState(clip.getBlockPos()).is(FluidTags.WATER)) {
            pos = clip.getBlockPos();
            isStuckInWater = true;
          } 
        } 
        if (onGround() || isStuckInWater) {
          BlockState currentState = level().getBlockState(pos);
          setDeltaMovement(getDeltaMovement().multiply(0.7D, -0.5D, 0.7D));
          if (!currentState.is(Blocks.MOVING_PISTON))
            if (!this.cancelDrop) {
              boolean mayReplace = currentState.canBeReplaced(new DirectionalPlaceContext(level(), pos, Direction.DOWN, ItemStack.EMPTY, Direction.UP));
              boolean wouldContinueFalling = (FallingBlock.isFree(level().getBlockState(pos.below())) && (!isConcrete || !isStuckInWater));
              boolean wouldSurvive = (this.blockState.canSurvive(level(), pos) && !wouldContinueFalling);
              if (mayReplace && wouldSurvive) {
                if (this.blockState.hasProperty(BlockStateProperties.WATERLOGGED) && level().getFluidState(pos).is(Fluids.WATER))
                  this.blockState = this.blockState.setValue(BlockStateProperties.WATERLOGGED, Boolean.valueOf(true)); 
                if (level().setBlock(pos, this.blockState, 3)) {
                  (serverLevel.getChunkSource()).chunkMap.sendToTrackingPlayers(this, new ClientboundBlockUpdatePacket(pos, level().getBlockState(pos)));
                  discard();
                  if (block instanceof Fallable) {
                    Fallable fallable = (Fallable)block;
                    fallable.onLand(level(), pos, this.blockState, currentState, this);
                  } 
                  if (this.blockData != null && this.blockState.hasBlockEntity()) {
                    BlockEntity blockEntity = level().getBlockEntity(pos);
                    if (blockEntity != null) {
                      try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(blockEntity.problemPath(), LOGGER)) {
                        RegistryAccess registryAccess = level().registryAccess();
                        TagValueOutput output = TagValueOutput.createWithContext(reporter, registryAccess);
                        blockEntity.saveWithoutMetadata(output);
                        CompoundTag merged = output.buildResult();
                        this.blockData.forEach((name, tag) -> merged.put(name, tag.copy()));
                        blockEntity.loadWithComponents(TagValueInput.create(reporter, registryAccess, merged));
                      } catch (Exception e) {
                        LOGGER.error("Failed to load block entity from falling block", (Throwable)e);
                      } 
                      blockEntity.setChanged();
                    } 
                  } 
                } else if (this.dropItem && serverLevel.getGameRules().get(GameRules.ENTITY_DROPS)) {
                  discard();
                  callOnBrokenAfterFall(block, pos);
                  spawnAtLocation(serverLevel, block);
                } 
              } else {
                discard();
                if (this.dropItem && serverLevel.getGameRules().get(GameRules.ENTITY_DROPS)) {
                  callOnBrokenAfterFall(block, pos);
                  spawnAtLocation(serverLevel, block);
                } 
              } 
            } else {
              discard();
              callOnBrokenAfterFall(block, pos);
            }  
        } else if ((this.time > 100 && (pos.getY() <= level().getMinY() || pos.getY() > level().getMaxY())) || this.time > 600) {
          if (this.dropItem && serverLevel.getGameRules().get(GameRules.ENTITY_DROPS))
            spawnAtLocation(serverLevel, block); 
          discard();
        } 
      } 
    } 
    setDeltaMovement(getDeltaMovement().scale((double)getAirDrag()));
  }
  
  public void callOnBrokenAfterFall(Block block, BlockPos pos) {
    if (block instanceof Fallable) {
      Fallable fallable = (Fallable)block;
      fallable.onBrokenAfterFall(level(), pos, this);
    } 
  }
  
  public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource damageSource) {
    if (!this.hurtEntities)
      return false; 
    int fallDistanceInt = Mth.ceil(fallDistance - 1.0D);
    if (fallDistanceInt < 0)
      return false; 
    Predicate<Entity> entitySelector = EntitySelector.NO_CREATIVE_OR_SPECTATOR.and(EntitySelector.LIVING_ENTITY_STILL_ALIVE);
    Block block = this.blockState.getBlock();
    Fallable fallable = (Fallable)block;
    DamageSource actualDamageSource = (block instanceof Fallable) ? 
      fallable.getFallDamageSource(this) : 
      damageSources().fallingBlock(this);
    float damage = (float)Math.min(Mth.floor((float)fallDistanceInt * this.fallDamagePerDistance), this.fallDamageMax);
    level().getEntities(this, getBoundingBox(), entitySelector).forEach(entity -> 
        entity.hurt(actualDamageSource, damage));
    boolean isAnvil = this.blockState.is(BlockTags.ANVIL);
    if (isAnvil && damage > 0.0F && this.random.nextFloat() < 0.05F + (float)fallDistanceInt * 0.05F) {
      BlockState newBlockState = AnvilBlock.damage(this.blockState);
      if (newBlockState == null) {
        this.cancelDrop = true;
      } else {
        this.blockState = newBlockState;
      } 
    } 
    return false;
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    output.store("BlockState", BlockState.CODEC, this.blockState);
    output.putInt("Time", this.time);
    output.putBoolean("DropItem", this.dropItem);
    output.putBoolean("HurtEntities", this.hurtEntities);
    output.putFloat("FallHurtAmount", this.fallDamagePerDistance);
    output.putInt("FallHurtMax", this.fallDamageMax);
    if (this.blockData != null)
      output.store("TileEntityData", CompoundTag.CODEC, this.blockData); 
    output.putBoolean("CancelDrop", this.cancelDrop);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    this.blockState = input.<BlockState>read("BlockState", BlockState.CODEC).orElse(DEFAULT_BLOCK_STATE);
    this.time = input.getIntOr("Time", 0);
    boolean defaultHurtEntities = this.blockState.is(BlockTags.ANVIL);
    this.hurtEntities = input.getBooleanOr("HurtEntities", defaultHurtEntities);
    this.fallDamagePerDistance = input.getFloatOr("FallHurtAmount", 0.0F);
    this.fallDamageMax = input.getIntOr("FallHurtMax", 40);
    this.dropItem = input.getBooleanOr("DropItem", true);
    this.blockData = input.<CompoundTag>read("TileEntityData", CompoundTag.CODEC).orElse(null);
    this.cancelDrop = input.getBooleanOr("CancelDrop", false);
  }
  
  public void setHurtsEntities(float damagePerDistance, int damageMax) {
    this.hurtEntities = true;
    this.fallDamagePerDistance = damagePerDistance;
    this.fallDamageMax = damageMax;
  }
  
  public void disableDrop() {
    this.cancelDrop = true;
  }
  
  public boolean displayFireAnimation() {
    return false;
  }
  
  public void fillCrashReportCategory(CrashReportCategory category) {
    super.fillCrashReportCategory(category);
    category.setDetail("Immitating BlockState", this.blockState.toString());
  }
  
  public BlockState getBlockState() {
    return this.blockState;
  }
  
  protected Component getTypeName() {
    return Component.translatable("entity.minecraft.falling_block_type", new Object[] { this.blockState.getBlock().getName() });
  }
  
  public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
    return new ClientboundAddEntityPacket(this, serverEntity, Block.getId(getBlockState()));
  }
  
  public void recreateFromPacket(ClientboundAddEntityPacket packet) {
    super.recreateFromPacket(packet);
    this.blockState = Block.stateById(packet.getData());
    this.blocksBuilding = true;
    double x = packet.getX();
    double y = packet.getY();
    double z = packet.getZ();
    setPos(x, y, z);
    setStartPos(blockPosition());
  }
  
  public Entity teleport(TeleportTransition transition) {
    ResourceKey<Level> newDimension = transition.newLevel().dimension();
    ResourceKey<Level> oldDimension = level().dimension();
    boolean fromOrToEnd = ((oldDimension == Level.END || newDimension == Level.END) && oldDimension != newDimension);
    Entity newEntity = super.teleport(transition);
    this.forceTickAfterTeleportToDuplicate = (newEntity != null && fromOrToEnd);
    return newEntity;
  }
}
