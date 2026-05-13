package net.minecraft.server;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundResetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Score;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.ScoreboardSaveData;

public class ServerScoreboard extends Scoreboard {
  private final MinecraftServer server;
  
  private final Set<Objective> trackedObjectives = Sets.newHashSet();
  
  private boolean dirty;
  
  public ServerScoreboard(MinecraftServer server) {
    this.server = server;
  }
  
  public void load(ScoreboardSaveData.Packed data) {
    ServerScoreboard serverScoreboard = this;
    data.objectives().forEach(x$0 -> rec$.loadObjective(x$0));
    serverScoreboard = this;
    data.scores().forEach(x$0 -> rec$.loadPlayerScore(x$0));
    data.displaySlots().forEach((slot, name) -> {
          Objective objective = getObjective(name);
          setDisplayObjective(slot, objective);
        });
    serverScoreboard = this;
    data.teams().forEach(x$0 -> rec$.loadPlayerTeam(x$0));
  }
  
  private ScoreboardSaveData.Packed store() {
    return new ScoreboardSaveData.Packed(packObjectives(), packPlayerScores(), packDisplaySlots(), packPlayerTeams());
  }
  
  protected void onScoreChanged(ScoreHolder owner, Objective objective, Score score) {
    super.onScoreChanged(owner, objective, score);
    if (this.trackedObjectives.contains(objective))
      this.server.getPlayerList().broadcastAll(new ClientboundSetScorePacket(owner.getScoreboardName(), objective.getName(), score.value(), Optional.ofNullable(score.display()), Optional.ofNullable(score.numberFormat()))); 
    setDirty();
  }
  
  protected void onScoreLockChanged(ScoreHolder owner, Objective objective) {
    super.onScoreLockChanged(owner, objective);
    setDirty();
  }
  
  public void onPlayerRemoved(ScoreHolder player) {
    super.onPlayerRemoved(player);
    this.server.getPlayerList().broadcastAll(new ClientboundResetScorePacket(player.getScoreboardName(), null));
    setDirty();
  }
  
  public void onPlayerScoreRemoved(ScoreHolder player, Objective objective) {
    super.onPlayerScoreRemoved(player, objective);
    if (this.trackedObjectives.contains(objective))
      this.server.getPlayerList().broadcastAll(new ClientboundResetScorePacket(player.getScoreboardName(), objective.getName())); 
    setDirty();
  }
  
  public void setDisplayObjective(DisplaySlot slot, Objective objective) {
    Objective old = getDisplayObjective(slot);
    super.setDisplayObjective(slot, objective);
    if (old != objective && old != null)
      if (getObjectiveDisplaySlotCount(old) > 0) {
        this.server.getPlayerList().broadcastAll(new ClientboundSetDisplayObjectivePacket(slot, objective));
      } else {
        stopTrackingObjective(old);
      }  
    if (objective != null)
      if (this.trackedObjectives.contains(objective)) {
        this.server.getPlayerList().broadcastAll(new ClientboundSetDisplayObjectivePacket(slot, objective));
      } else {
        startTrackingObjective(objective);
      }  
    setDirty();
  }
  
  public boolean addPlayerToTeam(String player, PlayerTeam team) {
    if (super.addPlayerToTeam(player, team)) {
      this.server.getPlayerList().broadcastAll(ClientboundSetPlayerTeamPacket.createPlayerPacket(team, player, ClientboundSetPlayerTeamPacket.Action.ADD));
      updatePlayerWaypoint(player);
      setDirty();
      return true;
    } 
    return false;
  }
  
  public void removePlayerFromTeam(String player, PlayerTeam team) {
    super.removePlayerFromTeam(player, team);
    this.server.getPlayerList().broadcastAll(ClientboundSetPlayerTeamPacket.createPlayerPacket(team, player, ClientboundSetPlayerTeamPacket.Action.REMOVE));
    updatePlayerWaypoint(player);
    setDirty();
  }
  
  public void onObjectiveAdded(Objective objective) {
    super.onObjectiveAdded(objective);
    setDirty();
  }
  
  public void onObjectiveChanged(Objective objective) {
    super.onObjectiveChanged(objective);
    if (this.trackedObjectives.contains(objective))
      this.server.getPlayerList().broadcastAll(new ClientboundSetObjectivePacket(objective, 2)); 
    setDirty();
  }
  
  public void onObjectiveRemoved(Objective objective) {
    super.onObjectiveRemoved(objective);
    if (this.trackedObjectives.contains(objective))
      stopTrackingObjective(objective); 
    setDirty();
  }
  
  public void onTeamAdded(PlayerTeam team) {
    super.onTeamAdded(team);
    this.server.getPlayerList().broadcastAll(ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(team, true));
    setDirty();
  }
  
  public void onTeamChanged(PlayerTeam team) {
    super.onTeamChanged(team);
    this.server.getPlayerList().broadcastAll(ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(team, false));
    updateTeamWaypoints(team);
    setDirty();
  }
  
  public void onTeamRemoved(PlayerTeam team) {
    super.onTeamRemoved(team);
    this.server.getPlayerList().broadcastAll(ClientboundSetPlayerTeamPacket.createRemovePacket(team));
    updateTeamWaypoints(team);
    setDirty();
  }
  
  protected void setDirty() {
    this.dirty = true;
  }
  
  public void storeToSaveDataIfDirty(ScoreboardSaveData saveData) {
    if (this.dirty) {
      this.dirty = false;
      saveData.setData(store());
    } 
  }
  
  public List<Packet<?>> getStartTrackingPackets(Objective objective) {
    List<Packet<?>> packets = Lists.newArrayList();
    packets.add(new ClientboundSetObjectivePacket(objective, 0));
    for (DisplaySlot slot : DisplaySlot.values()) {
      if (getDisplayObjective(slot) == objective)
        packets.add(new ClientboundSetDisplayObjectivePacket(slot, objective)); 
    } 
    for (PlayerScoreEntry score : listPlayerScores(objective))
      packets.add(new ClientboundSetScorePacket(score.owner(), objective.getName(), score.value(), Optional.ofNullable(score.display()), Optional.ofNullable(score.numberFormatOverride()))); 
    return packets;
  }
  
  public void startTrackingObjective(Objective objective) {
    List<Packet<?>> packets = getStartTrackingPackets(objective);
    for (ServerPlayer player : this.server.getPlayerList().getPlayers()) {
      for (Packet<?> packet : packets)
        player.connection.send(packet); 
    } 
    this.trackedObjectives.add(objective);
  }
  
  public List<Packet<?>> getStopTrackingPackets(Objective objective) {
    List<Packet<?>> packets = Lists.newArrayList();
    packets.add(new ClientboundSetObjectivePacket(objective, 1));
    for (DisplaySlot slot : DisplaySlot.values()) {
      if (getDisplayObjective(slot) == objective)
        packets.add(new ClientboundSetDisplayObjectivePacket(slot, objective)); 
    } 
    return packets;
  }
  
  public void stopTrackingObjective(Objective objective) {
    List<Packet<?>> packets = getStopTrackingPackets(objective);
    for (ServerPlayer player : this.server.getPlayerList().getPlayers()) {
      for (Packet<?> packet : packets)
        player.connection.send(packet); 
    } 
    this.trackedObjectives.remove(objective);
  }
  
  public int getObjectiveDisplaySlotCount(Objective objective) {
    int count = 0;
    for (DisplaySlot slot : DisplaySlot.values()) {
      if (getDisplayObjective(slot) == objective)
        count++; 
    } 
    return count;
  }
  
  private void updatePlayerWaypoint(String player) {
    ServerPlayer serverPlayer = this.server.getPlayerList().getPlayerByName(player);
    if (serverPlayer != null)
      serverPlayer.level().getWaypointManager().remakeConnections(serverPlayer); 
  }
  
  private void updateTeamWaypoints(PlayerTeam team) {
    for (ServerLevel level : this.server.getAllLevels())
      team.getPlayers().stream()
        .map(name -> this.server.getPlayerList().getPlayerByName(name))
        .filter(Objects::nonNull)
        .forEach(player -> level.getWaypointManager().remakeConnections(player)); 
  }
}
