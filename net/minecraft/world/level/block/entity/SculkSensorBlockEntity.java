package net.minecraft.world.level.block.entity;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.BlockPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class SculkSensorBlockEntity extends BlockEntity implements GameEventListener.Provider<VibrationSystem.Listener>, VibrationSystem {
  private static final int DEFAULT_LAST_VIBRATION_FREQUENCY = 0;
  
  private VibrationSystem.Data vibrationData;
  
  private final VibrationSystem.Listener vibrationListener;
  
  private final VibrationSystem.User vibrationUser;
  
  private int lastVibrationFrequency = 0;
  
  protected SculkSensorBlockEntity(BlockEntityType<?> type, BlockPos worldPosition, BlockState blockState) {
    super(type, worldPosition, blockState);
    this.vibrationUser = createVibrationUser();
    this.vibrationData = new VibrationSystem.Data();
    this.vibrationListener = new VibrationSystem.Listener(this);
  }
  
  public SculkSensorBlockEntity(BlockPos worldPosition, BlockState blockState) {
    this(BlockEntityTypes.SCULK_SENSOR, worldPosition, blockState);
  }
  
  public VibrationSystem.User createVibrationUser() {
    return new VibrationUser(getBlockPos());
  }
  
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    this.lastVibrationFrequency = input.getIntOr("last_vibration_frequency", 0);
    this.vibrationData = input.<VibrationSystem.Data>read("listener", VibrationSystem.Data.CODEC).orElseGet(net.minecraft.world.level.gameevent.vibrations.VibrationSystem.Data::new);
  }
  
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    output.putInt("last_vibration_frequency", this.lastVibrationFrequency);
    output.store("listener", VibrationSystem.Data.CODEC, this.vibrationData);
  }
  
  public VibrationSystem.Data getVibrationData() {
    return this.vibrationData;
  }
  
  public VibrationSystem.User getVibrationUser() {
    return this.vibrationUser;
  }
  
  public int getLastVibrationFrequency() {
    return this.lastVibrationFrequency;
  }
  
  public void setLastVibrationFrequency(int lastVibrationFrequency) {
    this.lastVibrationFrequency = lastVibrationFrequency;
  }
  
  public VibrationSystem.Listener getListener() {
    return this.vibrationListener;
  }
  
  protected class VibrationUser implements VibrationSystem.User {
    public static final int LISTENER_RANGE = 8;
    
    protected final BlockPos blockPos;
    
    private final PositionSource positionSource;
    
    public VibrationUser(BlockPos blockPos) {
      this.blockPos = blockPos;
      this.positionSource = new BlockPositionSource(blockPos);
    }
    
    public int getListenerRadius() {
      return 8;
    }
    
    public PositionSource getPositionSource() {
      return this.positionSource;
    }
    
    public boolean canTriggerAvoidVibration() {
      return true;
    }
    
    public boolean canReceiveVibration(ServerLevel level, BlockPos pos, Holder<GameEvent> event, GameEvent.Context context) {
      if (pos.equals(this.blockPos) && (event.is(GameEvent.BLOCK_DESTROY) || event.is(GameEvent.BLOCK_PLACE)))
        return false; 
      if (VibrationSystem.getGameEventFrequency(event) == 0)
        return false; 
      return SculkSensorBlock.canActivate(SculkSensorBlockEntity.this.getBlockState());
    }
    
    public void onReceiveVibration(ServerLevel level, BlockPos pos, Holder<GameEvent> event, Entity sourceEntity, Entity projectileOwner, float receivingDistance) {
      BlockState state = SculkSensorBlockEntity.this.getBlockState();
      if (SculkSensorBlock.canActivate(state)) {
        int eventFrequency = VibrationSystem.getGameEventFrequency(event);
        SculkSensorBlockEntity.this.setLastVibrationFrequency(eventFrequency);
        int calculatedPower = VibrationSystem.getRedstoneStrengthForDistance(receivingDistance, getListenerRadius());
        Block block = state.getBlock();
        if (block instanceof SculkSensorBlock) {
          SculkSensorBlock sculkSensorBlock = (SculkSensorBlock)block;
          sculkSensorBlock.activate(sourceEntity, level, this.blockPos, state, calculatedPower, eventFrequency);
        } 
      } 
    }
    
    public void onDataChanged() {
      SculkSensorBlockEntity.this.setChanged();
    }
    
    public boolean requiresAdjacentChunksToBeTicking() {
      return true;
    }
  }
}
