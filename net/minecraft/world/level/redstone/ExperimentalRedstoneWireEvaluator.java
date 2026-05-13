package net.minecraft.world.level.redstone;

import it.unimi.dsi.fastutil.objects.Object2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.debug.DebugSubscriptions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

public class ExperimentalRedstoneWireEvaluator extends RedstoneWireEvaluator {
  private final Deque<BlockPos> wiresToTurnOff = new ArrayDeque<>();
  
  private final Deque<BlockPos> wiresToTurnOn = new ArrayDeque<>();
  
  private final Object2IntMap<BlockPos> updatedWires = new Object2IntLinkedOpenHashMap();
  
  public ExperimentalRedstoneWireEvaluator(RedStoneWireBlock wireBlock) {
    super(wireBlock);
  }
  
  public void updatePowerStrength(Level level, BlockPos initialPos, BlockState ignored, Orientation orientation, boolean shapeUpdateWiresAroundInitialPosition) {
    Orientation initialOrientation = getInitialOrientation(level, orientation);
    calculateCurrentChanges(level, initialPos, initialOrientation);
    ObjectIterator<Object2IntMap.Entry<BlockPos>> iterator = this.updatedWires.object2IntEntrySet().iterator();
    boolean initialWire = true;
    while (iterator.hasNext()) {
      Object2IntMap.Entry<BlockPos> next = (Object2IntMap.Entry<BlockPos>)iterator.next();
      BlockPos pos = (BlockPos)next.getKey();
      int packed = next.getIntValue();
      int newLevel = unpackPower(packed);
      BlockState state = level.getBlockState(pos);
      if (state.is(this.wireBlock) && !((Integer)state.getValue(RedStoneWireBlock.POWER)).equals(Integer.valueOf(newLevel))) {
        int updateFlags = 2;
        if (!shapeUpdateWiresAroundInitialPosition || !initialWire)
          updateFlags |= 0x80; 
        level.setBlock(pos, state.setValue(RedStoneWireBlock.POWER, Integer.valueOf(newLevel)), updateFlags);
      } else {
        iterator.remove();
      } 
      initialWire = false;
    } 
    causeNeighborUpdates(level);
  }
  
  private void causeNeighborUpdates(Level level) {
    this.updatedWires.forEach((wirePos, packed) -> {
          Orientation orientation = unpackOrientation(packed);
          BlockState state = level.getBlockState(wirePos);
          for (Direction neighborDirection : orientation.getDirections()) {
            if (isConnected(state, neighborDirection)) {
              BlockPos neighborPos = wirePos.relative(neighborDirection);
              BlockState neighborState = level.getBlockState(neighborPos);
              Orientation neighborOrientation = orientation.withFrontPreserveUp(neighborDirection);
              level.neighborChanged(neighborState, neighborPos, this.wireBlock, neighborOrientation, false);
              if (neighborState.isRedstoneConductor(level, neighborPos))
                for (Direction direction : neighborOrientation.getDirections()) {
                  if (direction != neighborDirection.getOpposite())
                    level.neighborChanged(neighborPos.relative(direction), this.wireBlock, neighborOrientation.withFrontPreserveUp(direction)); 
                }  
            } 
          } 
        });
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (serverLevel.debugSynchronizers().hasAnySubscriberFor(DebugSubscriptions.REDSTONE_WIRE_ORIENTATIONS))
        this.updatedWires.forEach((wirePos, packed) -> 
            serverLevel.debugSynchronizers().sendBlockValue(wirePos, DebugSubscriptions.REDSTONE_WIRE_ORIENTATIONS, unpackOrientation(packed))); 
    } 
  }
  
  private static boolean isConnected(BlockState state, Direction direction) {
    EnumProperty<RedstoneSide> property = RedStoneWireBlock.PROPERTY_BY_DIRECTION.get(direction);
    if (property == null)
      return (direction == Direction.DOWN); 
    return ((RedstoneSide)state.getValue(property)).isConnected();
  }
  
  private static Orientation getInitialOrientation(Level level, Orientation incomingOrigination) {
    Orientation orientation;
    if (incomingOrigination != null) {
      orientation = incomingOrigination;
    } else {
      orientation = Orientation.random(level.getRandom());
    } 
    return orientation.withUp(Direction.UP).withSideBias(Orientation.SideBias.LEFT);
  }
  
  private void calculateCurrentChanges(Level level, BlockPos initialPosition, Orientation initialOrientation) {
    BlockState initialState = level.getBlockState(initialPosition);
    if (initialState.is(this.wireBlock)) {
      setPower(initialPosition, ((Integer)initialState.getValue(RedStoneWireBlock.POWER)).intValue(), initialOrientation);
      this.wiresToTurnOff.add(initialPosition);
    } else {
      propagateChangeToNeighbors(level, initialPosition, 0, initialOrientation, true);
    } 
    while (!this.wiresToTurnOff.isEmpty()) {
      int powerToSet;
      BlockPos pos = this.wiresToTurnOff.removeFirst();
      int packed = this.updatedWires.getInt(pos);
      Orientation orientation = unpackOrientation(packed);
      int oldPower = unpackPower(packed);
      int blockPower = getBlockSignal(level, pos);
      int wirePower = getIncomingWireSignal(level, pos);
      int newPower = Math.max(blockPower, wirePower);
      if (newPower < oldPower) {
        if (blockPower > 0 && !this.wiresToTurnOn.contains(pos))
          this.wiresToTurnOn.add(pos); 
        powerToSet = 0;
      } else {
        powerToSet = newPower;
      } 
      if (powerToSet != oldPower)
        setPower(pos, powerToSet, orientation); 
      propagateChangeToNeighbors(level, pos, powerToSet, orientation, (oldPower > newPower));
    } 
    while (!this.wiresToTurnOn.isEmpty()) {
      BlockPos pos = this.wiresToTurnOn.removeFirst();
      int packed = this.updatedWires.getInt(pos);
      int oldPower = unpackPower(packed);
      int blockPower = getBlockSignal(level, pos);
      int wirePower = getIncomingWireSignal(level, pos);
      int newPower = Math.max(blockPower, wirePower);
      Orientation orientation = unpackOrientation(packed);
      if (newPower > oldPower) {
        setPower(pos, newPower, orientation);
      } else if (newPower < oldPower) {
        throw new IllegalStateException("Turning off wire while trying to turn it on. Should not happen.");
      } 
      propagateChangeToNeighbors(level, pos, newPower, orientation, false);
    } 
  }
  
  private static int packOrientationAndPower(Orientation orientation, int power) {
    return orientation.getIndex() << 4 | power;
  }
  
  private static Orientation unpackOrientation(int packed) {
    return Orientation.fromIndex(packed >> 4);
  }
  
  private static int unpackPower(int packed) {
    return packed & 0xF;
  }
  
  private void setPower(BlockPos pos, int newPower, Orientation orientation) {
    this.updatedWires.compute(pos, (key, packed) -> {
          if (packed == null)
            return packOrientationAndPower(orientation, newPower); 
          return packOrientationAndPower(unpackOrientation(packed.intValue()), newPower);
        });
  }
  
  private void propagateChangeToNeighbors(Level level, BlockPos pos, int newPower, Orientation orientation, boolean allowTurningOff) {
    for (Direction directionHorizontal : orientation.getHorizontalDirections()) {
      BlockPos offsetPos = pos.relative(directionHorizontal);
      enqueueNeighborWire(level, offsetPos, newPower, orientation.withFront(directionHorizontal), allowTurningOff);
    } 
    for (Direction directionVertical : orientation.getVerticalDirections()) {
      BlockPos offsetPos = pos.relative(directionVertical);
      boolean solidBlock = level.getBlockState(offsetPos).isRedstoneConductor(level, offsetPos);
      for (Direction directionHorizontal : orientation.getHorizontalDirections()) {
        BlockPos neighbor = pos.relative(directionHorizontal);
        if (directionVertical == Direction.UP && !solidBlock) {
          BlockPos neighborWire = offsetPos.relative(directionHorizontal);
          enqueueNeighborWire(level, neighborWire, newPower, orientation.withFront(directionHorizontal), allowTurningOff);
          continue;
        } 
        if (directionVertical == Direction.DOWN && !level.getBlockState(neighbor).isRedstoneConductor(level, neighbor)) {
          BlockPos neighborWire = offsetPos.relative(directionHorizontal);
          enqueueNeighborWire(level, neighborWire, newPower, orientation.withFront(directionHorizontal), allowTurningOff);
        } 
      } 
    } 
  }
  
  private void enqueueNeighborWire(Level level, BlockPos pos, int newFromPower, Orientation orientation, boolean allowTurningOff) {
    BlockState state = level.getBlockState(pos);
    if (state.is(this.wireBlock)) {
      int toPower = getWireSignal(pos, state);
      if (toPower < newFromPower - 1 && !this.wiresToTurnOn.contains(pos)) {
        this.wiresToTurnOn.add(pos);
        setPower(pos, toPower, orientation);
      } 
      if (allowTurningOff)
        if (toPower > newFromPower && !this.wiresToTurnOff.contains(pos)) {
          this.wiresToTurnOff.add(pos);
          setPower(pos, toPower, orientation);
        }  
    } 
  }
  
  protected int getWireSignal(BlockPos pos, BlockState state) {
    int packed = this.updatedWires.getOrDefault(pos, -1);
    if (packed != -1)
      return unpackPower(packed); 
    return super.getWireSignal(pos, state);
  }
}
