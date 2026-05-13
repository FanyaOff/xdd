package net.minecraft.server;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundTickingStatePacket;
import net.minecraft.network.protocol.game.ClientboundTickingStepPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.TimeUtil;
import net.minecraft.world.TickRateManager;

public class ServerTickRateManager extends TickRateManager {
  private long remainingSprintTicks = 0L;
  
  private long sprintTickStartTime = 0L;
  
  private long sprintTimeSpend = 0L;
  
  private long scheduledCurrentSprintTicks = 0L;
  
  private boolean previousIsFrozen = false;
  
  private final MinecraftServer server;
  
  public ServerTickRateManager(MinecraftServer server) {
    this.server = server;
  }
  
  public boolean isSprinting() {
    return (this.scheduledCurrentSprintTicks > 0L);
  }
  
  public void setFrozen(boolean frozen) {
    super.setFrozen(frozen);
    updateStateToClients();
  }
  
  private void updateStateToClients() {
    this.server.getPlayerList().broadcastAll(ClientboundTickingStatePacket.from(this));
  }
  
  private void updateStepTicks() {
    this.server.getPlayerList().broadcastAll(ClientboundTickingStepPacket.from(this));
  }
  
  public boolean stepGameIfPaused(int ticks) {
    if (!isFrozen())
      return false; 
    this.frozenTicksToRun = ticks;
    updateStepTicks();
    return true;
  }
  
  public boolean stopStepping() {
    if (this.frozenTicksToRun > 0) {
      this.frozenTicksToRun = 0;
      updateStepTicks();
      return true;
    } 
    return false;
  }
  
  public boolean stopSprinting() {
    if (this.remainingSprintTicks > 0L) {
      finishTickSprint();
      return true;
    } 
    return false;
  }
  
  public boolean requestGameToSprint(int time) {
    boolean interrupted = (this.remainingSprintTicks > 0L);
    this.sprintTimeSpend = 0L;
    this.scheduledCurrentSprintTicks = (long)time;
    this.remainingSprintTicks = (long)time;
    this.previousIsFrozen = isFrozen();
    setFrozen(false);
    return interrupted;
  }
  
  private void finishTickSprint() {
    long completedTicks = this.scheduledCurrentSprintTicks - this.remainingSprintTicks;
    double millisecondsToComplete = Math.max(1.0D, (double)this.sprintTimeSpend) / (double)TimeUtil.NANOSECONDS_PER_MILLISECOND;
    int ticksPerSecond = (int)((double)(TimeUtil.MILLISECONDS_PER_SECOND * completedTicks) / millisecondsToComplete);
    String millisecondsPerTick = String.format(Locale.ROOT, "%.2f", (completedTicks == 0L) ? (double)millisecondsPerTick() : (millisecondsToComplete / (double)completedTicks));
    this.scheduledCurrentSprintTicks = 0L;
    this.sprintTimeSpend = 0L;
    this.server.createCommandSourceStack().sendSuccess(() -> Component.translatable("commands.tick.sprint.report", new Object[] { ticksPerSecond, millisecondsPerTick }), true);
    this.remainingSprintTicks = 0L;
    setFrozen(this.previousIsFrozen);
    this.server.onTickRateChanged();
  }
  
  public boolean checkShouldSprintThisTick() {
    if (!this.runGameElements)
      return false; 
    if (this.remainingSprintTicks > 0L) {
      this.sprintTickStartTime = System.nanoTime();
      this.remainingSprintTicks--;
      return true;
    } 
    finishTickSprint();
    return false;
  }
  
  public void endTickWork() {
    this.sprintTimeSpend += System.nanoTime() - this.sprintTickStartTime;
  }
  
  public void setTickRate(float rate) {
    super.setTickRate(rate);
    this.server.onTickRateChanged();
    updateStateToClients();
  }
  
  public void updateJoiningPlayer(ServerPlayer player) {
    player.connection.send(ClientboundTickingStatePacket.from(this));
    player.connection.send(ClientboundTickingStepPacket.from(this));
  }
}
