package net.minecraft.world.entity.item;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class PrimedTnt extends Entity implements TraceableEntity {
  private static final EntityDataAccessor<Integer> DATA_FUSE_ID = SynchedEntityData.defineId(PrimedTnt.class, EntityDataSerializers.INT);
  
  private static final EntityDataAccessor<BlockState> DATA_BLOCK_STATE_ID = SynchedEntityData.defineId(PrimedTnt.class, EntityDataSerializers.BLOCK_STATE);
  
  public static final short DEFAULT_FUSE_TIME = 80;
  
  public static final int NO_FUSE = -1;
  
  private static final float DEFAULT_EXPLOSION_POWER = 4.0F;
  
  private static final BlockState DEFAULT_BLOCK_STATE = Blocks.TNT.defaultBlockState();
  
  private static final String TAG_BLOCK_STATE = "block_state";
  
  public static final String TAG_FUSE = "fuse";
  
  private static final String TAG_EXPLOSION_POWER = "explosion_power";
  
  public static final ExplosionDamageCalculator USED_PORTAL_DAMAGE_CALCULATOR = new ExplosionDamageCalculator() {
      public boolean shouldBlockExplode(Explosion explosion, BlockGetter level, BlockPos pos, BlockState state, float power) {
        if (state.is(Blocks.NETHER_PORTAL))
          return false; 
        return super.shouldBlockExplode(explosion, level, pos, state, power);
      }
      
      public Optional<Float> getBlockExplosionResistance(Explosion explosion, BlockGetter level, BlockPos pos, BlockState block, FluidState fluid) {
        if (block.is(Blocks.NETHER_PORTAL))
          return Optional.empty(); 
        return super.getBlockExplosionResistance(explosion, level, pos, block, fluid);
      }
    };
  
  private EntityReference<LivingEntity> owner;
  
  private boolean usedPortal;
  
  private float explosionPower = 4.0F;
  
  public PrimedTnt(EntityType<? extends PrimedTnt> type, Level level) {
    super(type, level);
    this.blocksBuilding = true;
  }
  
  public PrimedTnt(Level level, double x, double y, double z, LivingEntity owner) {
    this(EntityTypes.TNT, level);
    setPos(x, y, z);
    double rot = level.getRandom().nextDouble() * 6.2831854820251465D;
    setDeltaMovement(
        -Math.sin(rot) * 0.02D, 0.20000000298023224D, 
        
        -Math.cos(rot) * 0.02D);
    setFuse(80);
    this.xo = x;
    this.yo = y;
    this.zo = z;
    this.owner = EntityReference.of(owner);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    entityData.define(DATA_FUSE_ID, Integer.valueOf(80));
    entityData.define(DATA_BLOCK_STATE_ID, DEFAULT_BLOCK_STATE);
  }
  
  protected Entity.MovementEmission getMovementEmission() {
    return Entity.MovementEmission.NONE;
  }
  
  public boolean isPickable() {
    return !isRemoved();
  }
  
  protected double getDefaultGravity() {
    return 0.04D;
  }
  
  public void tick() {
    handlePortal();
    applyGravity();
    move(MoverType.SELF, getDeltaMovement());
    applyEffectsFromBlocks();
    setDeltaMovement(getDeltaMovement().scale((double)getAirDrag()));
    if (onGround())
      setDeltaMovement(getDeltaMovement().multiply(0.7D, -0.5D, 0.7D)); 
    int fuse = getFuse() - 1;
    setFuse(fuse);
    if (fuse <= 0) {
      discard();
      if (!level().isClientSide())
        explode(); 
    } else {
      updateFluidInteraction();
      if (level().isClientSide())
        level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.5D, getZ(), 0.0D, 0.0D, 0.0D); 
    } 
  }
  
  private void explode() {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (serverLevel.getGameRules().get(GameRules.TNT_EXPLODES))
        level().explode(this, Explosion.getDefaultDamageSource(level(), this), this.usedPortal ? USED_PORTAL_DAMAGE_CALCULATOR : null, getX(), getY(0.0625D), getZ(), this.explosionPower, false, Level.ExplosionInteraction.TNT); 
    } 
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    output.putShort("fuse", (short)getFuse());
    output.store("block_state", BlockState.CODEC, getBlockState());
    if (this.explosionPower != 4.0F)
      output.putFloat("explosion_power", this.explosionPower); 
    EntityReference.store(this.owner, output, "owner");
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    setFuse(input.getShortOr("fuse", (short)80));
    setBlockState(input.<BlockState>read("block_state", BlockState.CODEC).orElse(DEFAULT_BLOCK_STATE));
    this.explosionPower = Mth.clamp(input.getFloatOr("explosion_power", 4.0F), 0.0F, 128.0F);
    this.owner = EntityReference.read(input, "owner");
  }
  
  public LivingEntity getOwner() {
    return EntityReference.getLivingEntity(this.owner, level());
  }
  
  public void restoreFrom(Entity oldEntity) {
    super.restoreFrom(oldEntity);
    if (oldEntity instanceof PrimedTnt) {
      PrimedTnt primedTnt = (PrimedTnt)oldEntity;
      this.owner = primedTnt.owner;
    } 
  }
  
  public void setFuse(int time) {
    this.entityData.set(DATA_FUSE_ID, Integer.valueOf(time));
  }
  
  public int getFuse() {
    return this.entityData.get(DATA_FUSE_ID);
  }
  
  public static int getRandomShortFuse(int fuse, RandomSource random) {
    return random.nextInt(Math.max(1, fuse / 4)) + fuse / 8;
  }
  
  public void setBlockState(BlockState blockState) {
    this.entityData.set(DATA_BLOCK_STATE_ID, blockState);
  }
  
  public BlockState getBlockState() {
    return this.entityData.<BlockState>get(DATA_BLOCK_STATE_ID);
  }
  
  private void setUsedPortal(boolean usedPortal) {
    this.usedPortal = usedPortal;
  }
  
  public Entity teleport(TeleportTransition transition) {
    Entity newEntity = super.teleport(transition);
    if (newEntity instanceof PrimedTnt) {
      PrimedTnt tnt = (PrimedTnt)newEntity;
      tnt.setUsedPortal(true);
    } 
    return newEntity;
  }
  
  public final boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    return false;
  }
}
