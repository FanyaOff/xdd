package net.minecraft.server.waypoints;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Sets;
import com.google.common.collect.Table;
import com.google.common.collect.Tables;
import com.google.common.collect.UnmodifiableIterator;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.waypoints.Waypoint;
import net.minecraft.world.waypoints.WaypointManager;
import net.minecraft.world.waypoints.WaypointTransmitter;

public class ServerWaypointManager implements WaypointManager<WaypointTransmitter> {
  private final Set<WaypointTransmitter> waypoints = new HashSet<>();
  
  private final Set<ServerPlayer> players = new HashSet<>();
  
  private final Table<ServerPlayer, WaypointTransmitter, WaypointTransmitter.Connection> connections = (Table<ServerPlayer, WaypointTransmitter, WaypointTransmitter.Connection>)HashBasedTable.create();
  
  public void trackWaypoint(WaypointTransmitter waypoint) {
    this.waypoints.add(waypoint);
    for (ServerPlayer player : this.players)
      createConnection(player, waypoint); 
  }
  
  public void updateWaypoint(WaypointTransmitter waypoint) {
    if (!this.waypoints.contains(waypoint))
      return; 
    Map<ServerPlayer, WaypointTransmitter.Connection> playerConnection = Tables.transpose(this.connections).row(waypoint);
    Sets.SetView<ServerPlayer> potentialPlayers = Sets.difference(this.players, playerConnection.keySet());
    for (UnmodifiableIterator<Map.Entry<ServerPlayer, WaypointTransmitter.Connection>> unmodifiableIterator2 = ImmutableSet.copyOf(playerConnection.entrySet()).iterator(); unmodifiableIterator2.hasNext(); ) {
      Map.Entry<ServerPlayer, WaypointTransmitter.Connection> waypointConnection = unmodifiableIterator2.next();
      updateConnection(waypointConnection.getKey(), waypoint, waypointConnection.getValue());
    } 
    for (UnmodifiableIterator<Map.Entry<ServerPlayer, WaypointTransmitter.Connection>> unmodifiableIterator1 = potentialPlayers.iterator(); unmodifiableIterator1.hasNext(); ) {
      ServerPlayer player = (ServerPlayer)unmodifiableIterator1.next();
      createConnection(player, waypoint);
    } 
  }
  
  public void untrackWaypoint(WaypointTransmitter waypoint) {
    this.connections.column(waypoint).forEach((player, connection) -> 
        connection.disconnect());
    Tables.transpose(this.connections).row(waypoint).clear();
    this.waypoints.remove(waypoint);
  }
  
  public void addPlayer(ServerPlayer player) {
    this.players.add(player);
    for (WaypointTransmitter waypoint : this.waypoints)
      createConnection(player, waypoint); 
    if (player.isTransmittingWaypoint())
      trackWaypoint(player); 
  }
  
  public void updatePlayer(ServerPlayer player) {
    Map<WaypointTransmitter, WaypointTransmitter.Connection> waypointConnections = this.connections.row(player);
    Sets.SetView<WaypointTransmitter> potentialWaypoints = Sets.difference(this.waypoints, waypointConnections.keySet());
    for (UnmodifiableIterator<Map.Entry<WaypointTransmitter, WaypointTransmitter.Connection>> unmodifiableIterator2 = ImmutableSet.copyOf(waypointConnections.entrySet()).iterator(); unmodifiableIterator2.hasNext(); ) {
      Map.Entry<WaypointTransmitter, WaypointTransmitter.Connection> waypointConnection = unmodifiableIterator2.next();
      updateConnection(player, waypointConnection.getKey(), waypointConnection.getValue());
    } 
    for (UnmodifiableIterator<Map.Entry<WaypointTransmitter, WaypointTransmitter.Connection>> unmodifiableIterator1 = potentialWaypoints.iterator(); unmodifiableIterator1.hasNext(); ) {
      WaypointTransmitter waypoint = (WaypointTransmitter)unmodifiableIterator1.next();
      createConnection(player, waypoint);
    } 
  }
  
  public void removePlayer(ServerPlayer player) {
    this.connections.row(player).values().removeIf(connection -> {
          connection.disconnect();
          return true;
        });
    untrackWaypoint(player);
    this.players.remove(player);
  }
  
  public void breakAllConnections() {
    this.connections.values().forEach(WaypointTransmitter.Connection::disconnect);
    this.connections.clear();
  }
  
  public void remakeConnections(WaypointTransmitter waypoint) {
    for (ServerPlayer player : this.players)
      createConnection(player, waypoint); 
  }
  
  public Set<WaypointTransmitter> transmitters() {
    return this.waypoints;
  }
  
  private static boolean isLocatorBarEnabledFor(ServerPlayer player) {
    return player.level().getGameRules().get(GameRules.LOCATOR_BAR);
  }
  
  private void createConnection(ServerPlayer player, WaypointTransmitter waypoint) {
    if (player == waypoint)
      return; 
    if (!isLocatorBarEnabledFor(player))
      return; 
    waypoint.makeWaypointConnectionWith(player).ifPresentOrElse(connection -> {
          this.connections.put(player, waypoint, connection);
          connection.connect();
        }, () -> {
          WaypointTransmitter.Connection connection = (WaypointTransmitter.Connection)this.connections.remove(player, waypoint);
          if (connection != null)
            connection.disconnect(); 
        });
  }
  
  private void updateConnection(ServerPlayer player, WaypointTransmitter waypoint, WaypointTransmitter.Connection connection) {
    if (player == waypoint)
      return; 
    if (!isLocatorBarEnabledFor(player))
      return; 
    if (!connection.isBroken()) {
      connection.update();
      return;
    } 
    waypoint.makeWaypointConnectionWith(player).ifPresentOrElse(newConnection -> {
          newConnection.connect();
          this.connections.put(player, waypoint, newConnection);
        }, () -> {
          connection.disconnect();
          this.connections.remove(player, waypoint);
        });
  }
}
