package net.minecraft.world.level.block.entity;

import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;

public abstract class ContainerOpenersCounter {
  private static final int CHECK_TICK_DELAY = 5;
  
  private int openCount;
  
  private double maxInteractionRange;
  
  public void incrementOpeners(LivingEntity entity, Level level, BlockPos pos, BlockState blockState, double maxInteractionRange) {
    int previous = this.openCount++;
    if (previous == 0) {
      onOpen(level, pos, blockState);
      level.gameEvent(entity, GameEvent.CONTAINER_OPEN, pos);
      scheduleRecheck(level, pos, blockState);
    } 
    openerCountChanged(level, pos, blockState, previous, this.openCount);
    this.maxInteractionRange = Math.max(maxInteractionRange, this.maxInteractionRange);
  }
  
  public void decrementOpeners(LivingEntity entity, Level level, BlockPos pos, BlockState blockState) {
    int previous = this.openCount--;
    if (this.openCount == 0) {
      onClose(level, pos, blockState);
      level.gameEvent(entity, GameEvent.CONTAINER_CLOSE, pos);
      this.maxInteractionRange = 0.0D;
    } 
    openerCountChanged(level, pos, blockState, previous, this.openCount);
  }
  
  public List<ContainerUser> getEntitiesWithContainerOpen(Level level, BlockPos pos) {
    double range = this.maxInteractionRange + 4.0D;
    AABB searchBox = new AABB(pos).inflate(range);
    return (List<ContainerUser>)level.getEntities((Entity)null, searchBox, entity -> hasContainerOpen(entity, pos)).stream()
      .map(entity -> entity)
      .collect(Collectors.toList());
  }
  
  private boolean hasContainerOpen(Entity entity, BlockPos blockPos) {
    if (entity instanceof ContainerUser) {
      ContainerUser containerUser = (ContainerUser)entity;
      if (!containerUser.getLivingEntity().isSpectator())
        return containerUser.hasContainerOpen(this, blockPos); 
    } 
    return false;
  }
  
  public void recheckOpeners(Level level, BlockPos pos, BlockState blockState) {
    List<ContainerUser> containerUsers = getEntitiesWithContainerOpen(level, pos);
    this.maxInteractionRange = 0.0D;
    for (ContainerUser containerUser : containerUsers)
      this.maxInteractionRange = Math.max(containerUser.getContainerInteractionRange(), this.maxInteractionRange); 
    int openCount = containerUsers.size();
    int prevCount = this.openCount;
    if (prevCount != openCount) {
      boolean isOpen = (openCount != 0);
      boolean wasOpen = (prevCount != 0);
      if (isOpen && !wasOpen) {
        onOpen(level, pos, blockState);
        level.gameEvent(null, GameEvent.CONTAINER_OPEN, pos);
      } else if (!isOpen) {
        onClose(level, pos, blockState);
        level.gameEvent(null, GameEvent.CONTAINER_CLOSE, pos);
      } 
      this.openCount = openCount;
    } 
    openerCountChanged(level, pos, blockState, prevCount, openCount);
    if (openCount > 0)
      scheduleRecheck(level, pos, blockState); 
  }
  
  public int getOpenerCount() {
    return this.openCount;
  }
  
  private static void scheduleRecheck(Level level, BlockPos blockPos, BlockState blockState) {
    level.scheduleTick(blockPos, blockState.getBlock(), 5);
  }
  
  protected abstract void onOpen(Level paramLevel, BlockPos paramBlockPos, BlockState paramBlockState);
  
  protected abstract void onClose(Level paramLevel, BlockPos paramBlockPos, BlockState paramBlockState);
  
  protected abstract void openerCountChanged(Level paramLevel, BlockPos paramBlockPos, BlockState paramBlockState, int paramInt1, int paramInt2);
  
  public abstract boolean isOwnContainer(Player paramPlayer);
}
