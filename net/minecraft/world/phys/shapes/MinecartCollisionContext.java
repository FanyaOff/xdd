package net.minecraft.world.phys.shapes;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;

public class MinecartCollisionContext extends EntityCollisionContext {
  private BlockPos ingoreBelow;
  
  private BlockPos slopeIgnore;
  
  protected MinecartCollisionContext(AbstractMinecart entity, boolean alwaysStandOnFluid) {
    super(entity, alwaysStandOnFluid, false);
    setupContext(entity);
  }
  
  private void setupContext(AbstractMinecart entity) {
    BlockPos currentRailPos = entity.getCurrentBlockPosOrRailBelow();
    BlockState currentState = entity.level().getBlockState(currentRailPos);
    boolean onRails = BaseRailBlock.isRail(currentState);
    if (onRails) {
      this.ingoreBelow = currentRailPos.below();
      RailShape shape = (RailShape)currentState.getValue(((BaseRailBlock)currentState.getBlock()).getShapeProperty());
      if (shape.isSlope()) {
        switch (shape) {
          case ASCENDING_EAST:
          
          case ASCENDING_WEST:
          
          case ASCENDING_NORTH:
          
          case ASCENDING_SOUTH:
          
          default:
            break;
        } 
        this.slopeIgnore = 



          
          null;
      } 
    } 
  }
  
  public VoxelShape getCollisionShape(BlockState state, CollisionGetter collisionGetter, BlockPos pos) {
    if (pos.equals(this.ingoreBelow) || pos.equals(this.slopeIgnore))
      return Shapes.empty(); 
    return super.getCollisionShape(state, collisionGetter, pos);
  }
}
