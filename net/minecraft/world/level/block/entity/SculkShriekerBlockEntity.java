package net.minecraft.world.level.block.entity;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.OptionalInt;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.GameEventTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.SpawnUtil;
import net.minecraft.util.Util;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.monster.warden.WardenSpawnTracker;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.BlockPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class SculkShriekerBlockEntity extends BlockEntity implements GameEventListener.Provider<VibrationSystem.Listener>, VibrationSystem {
  private static final int WARNING_SOUND_RADIUS = 10;
  
  private static final int WARDEN_SPAWN_ATTEMPTS = 20;
  
  private static final int WARDEN_SPAWN_RANGE_XZ = 5;
  
  private static final int WARDEN_SPAWN_RANGE_Y = 6;
  
  private static final int DARKNESS_RADIUS = 40;
  
  private static final int SHRIEKING_TICKS = 90;
  
  private static final Int2ObjectMap<SoundEvent> SOUND_BY_LEVEL = (Int2ObjectMap<SoundEvent>)Util.make(new Int2ObjectOpenHashMap(), map -> {
        map.put(1, SoundEvents.WARDEN_NEARBY_CLOSE);
        map.put(2, SoundEvents.WARDEN_NEARBY_CLOSER);
        map.put(3, SoundEvents.WARDEN_NEARBY_CLOSEST);
        map.put(4, SoundEvents.WARDEN_LISTENING_ANGRY);
      });
  
  private static final int DEFAULT_WARNING_LEVEL = 0;
  
  private int warningLevel = 0;
  
  private final VibrationSystem.User vibrationUser;
  
  private VibrationSystem.Data vibrationData;
  
  private final VibrationSystem.Listener vibrationListener;
  
  public SculkShriekerBlockEntity(BlockPos worldPosition, BlockState blockState) {
    super(BlockEntityTypes.SCULK_SHRIEKER, worldPosition, blockState);
    this.vibrationUser = new VibrationUser();
    this.vibrationData = new VibrationSystem.Data();
    this.vibrationListener = new VibrationSystem.Listener(this);
  }
  
  public VibrationSystem.Data getVibrationData() {
    return this.vibrationData;
  }
  
  public VibrationSystem.User getVibrationUser() {
    return this.vibrationUser;
  }
  
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    this.warningLevel = input.getIntOr("warning_level", 0);
    this.vibrationData = input.<VibrationSystem.Data>read("listener", VibrationSystem.Data.CODEC).orElseGet(net.minecraft.world.level.gameevent.vibrations.VibrationSystem.Data::new);
  }
  
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    output.putInt("warning_level", this.warningLevel);
    output.store("listener", VibrationSystem.Data.CODEC, this.vibrationData);
  }
  
  public static ServerPlayer tryGetPlayer(Entity sourceEntity) {
    if (sourceEntity instanceof ServerPlayer) {
      ServerPlayer player = (ServerPlayer)sourceEntity;
      return player;
    } 
    if (sourceEntity != null) {
      LivingEntity livingEntity = sourceEntity.getControllingPassenger();
      if (livingEntity instanceof ServerPlayer) {
        ServerPlayer player = (ServerPlayer)livingEntity;
        return player;
      } 
    } 
    if (sourceEntity instanceof Projectile) {
      Projectile projectile = (Projectile)sourceEntity;
      Entity entity = projectile.getOwner();
      if (entity instanceof ServerPlayer) {
        ServerPlayer player = (ServerPlayer)entity;
        return player;
      } 
    } 
    if (sourceEntity instanceof ItemEntity) {
      ItemEntity item = (ItemEntity)sourceEntity;
      Entity entity = item.getOwner();
      if (entity instanceof ServerPlayer) {
        ServerPlayer player = (ServerPlayer)entity;
        return player;
      } 
    } 
    return null;
  }
  
  public void tryShriek(ServerLevel level, ServerPlayer player) {
    if (player == null)
      return; 
    BlockState state = getBlockState();
    if ((Boolean)state.getValue(SculkShriekerBlock.SHRIEKING))
      return; 
    this.warningLevel = 0;
    if (canRespond(level) && !tryToWarn(level, player))
      return; 
    shriek(level, player);
  }
  
  private boolean tryToWarn(ServerLevel level, ServerPlayer player) {
    OptionalInt maybeWarningLevel = WardenSpawnTracker.tryWarn(level, getBlockPos(), player);
    maybeWarningLevel.ifPresent(warningLevel -> this.warningLevel = warningLevel);
    return maybeWarningLevel.isPresent();
  }
  
  private void shriek(ServerLevel level, Entity sourceEntity) {
    BlockPos pos = getBlockPos();
    BlockState state = getBlockState();
    level.setBlock(pos, state.setValue(SculkShriekerBlock.SHRIEKING, Boolean.valueOf(true)), 2);
    level.scheduleTick(pos, state.getBlock(), 90);
    level.levelEvent(3007, pos, 0);
    level.gameEvent(GameEvent.SHRIEK, pos, GameEvent.Context.of(sourceEntity));
  }
  
  private boolean canRespond(ServerLevel level) {
    return ((Boolean)getBlockState().getValue(SculkShriekerBlock.CAN_SUMMON) && 
      level.getDifficulty() != Difficulty.PEACEFUL && 
      level.getGameRules().get(GameRules.SPAWN_WARDENS));
  }
  
  public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    if ((Boolean)state.getValue(SculkShriekerBlock.SHRIEKING)) {
      Level level = this.level;
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        tryRespond(serverLevel);
      } 
    } 
  }
  
  public void tryRespond(ServerLevel level) {
    if (canRespond(level) && this.warningLevel > 0) {
      if (!trySummonWarden(level))
        playWardenReplySound(level); 
      Warden.applyDarknessAround(level, Vec3.atCenterOf(getBlockPos()), null, 40);
    } 
  }
  
  private void playWardenReplySound(Level level) {
    SoundEvent sound = (SoundEvent)SOUND_BY_LEVEL.get(this.warningLevel);
    if (sound != null) {
      BlockPos pos = getBlockPos();
      RandomSource random = level.getRandom();
      int x = pos.getX() + Mth.randomBetweenInclusive(random, -10, 10);
      int y = pos.getY() + Mth.randomBetweenInclusive(random, -10, 10);
      int z = pos.getZ() + Mth.randomBetweenInclusive(random, -10, 10);
      level.playSound(null, (double)x, (double)y, (double)z, sound, SoundSource.HOSTILE, 5.0F, 1.0F);
    } 
  }
  
  private boolean trySummonWarden(ServerLevel level) {
    if (this.warningLevel < 4)
      return false; 
    return SpawnUtil.<Warden>trySpawnMob(EntityTypes.WARDEN, EntitySpawnReason.TRIGGERED, level, getBlockPos(), 20, 5, 6, SpawnUtil.Strategy.ON_TOP_OF_COLLIDER, false).isPresent();
  }
  
  public VibrationSystem.Listener getListener() {
    return this.vibrationListener;
  }
  
  private class VibrationUser implements VibrationSystem.User {
    private static final int LISTENER_RADIUS = 8;
    
    private final PositionSource positionSource = new BlockPositionSource(SculkShriekerBlockEntity.this.worldPosition);
    
    public int getListenerRadius() {
      return 8;
    }
    
    public PositionSource getPositionSource() {
      return this.positionSource;
    }
    
    public TagKey<GameEvent> getListenableEvents() {
      return GameEventTags.SHRIEKER_CAN_LISTEN;
    }
    
    public boolean canReceiveVibration(ServerLevel level, BlockPos pos, Holder<GameEvent> event, GameEvent.Context context) {
      return (!((Boolean)SculkShriekerBlockEntity.this.getBlockState().getValue(SculkShriekerBlock.SHRIEKING)) && SculkShriekerBlockEntity.tryGetPlayer(context.sourceEntity()) != null);
    }
    
    public void onReceiveVibration(ServerLevel level, BlockPos pos, Holder<GameEvent> event, Entity sourceEntity, Entity projectileOwner, float receivingDistance) {
      SculkShriekerBlockEntity.this.tryShriek(level, SculkShriekerBlockEntity.tryGetPlayer((projectileOwner != null) ? projectileOwner : sourceEntity));
    }
    
    public void onDataChanged() {
      SculkShriekerBlockEntity.this.setChanged();
    }
    
    public boolean requiresAdjacentChunksToBeTicking() {
      return true;
    }
  }
}
