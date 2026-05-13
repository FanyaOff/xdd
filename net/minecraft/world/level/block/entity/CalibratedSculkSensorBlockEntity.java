package net.minecraft.world.level.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CalibratedSculkSensorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;

public class CalibratedSculkSensorBlockEntity extends SculkSensorBlockEntity {
  public CalibratedSculkSensorBlockEntity(BlockPos worldPosition, BlockState blockState) {
    super(BlockEntityTypes.CALIBRATED_SCULK_SENSOR, worldPosition, blockState);
  }
  
  public VibrationSystem.User createVibrationUser() {
    return new VibrationUser(getBlockPos());
  }
  
  protected class VibrationUser extends SculkSensorBlockEntity.VibrationUser {
    public VibrationUser(BlockPos blockPos) {
      super(blockPos);
    }
    
    public int getListenerRadius() {
      return 16;
    }
    
    public boolean canReceiveVibration(ServerLevel level, BlockPos pos, Holder<GameEvent> event, GameEvent.Context context) {
      int comparisonType = getBackSignal(level, this.blockPos, CalibratedSculkSensorBlockEntity.this.getBlockState());
      if (comparisonType != 0 && VibrationSystem.getGameEventFrequency(event) != comparisonType)
        return false; 
      return super.canReceiveVibration(level, pos, event, context);
    }
    
    private int getBackSignal(Level level, BlockPos pos, BlockState state) {
      Direction direction = ((Direction)state.getValue(CalibratedSculkSensorBlock.FACING)).getOpposite();
      return level.getSignal(pos.relative(direction), direction);
    }
  }
}
