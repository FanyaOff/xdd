package net.minecraft.server.level;

import com.google.common.base.Objects;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.world.BossEvent;

public class ServerBossEvent extends BossEvent {
  private final Set<ServerPlayer> players = Sets.newHashSet();
  
  private final Set<ServerPlayer> unmodifiablePlayers = Collections.unmodifiableSet(this.players);
  
  private boolean visible = true;
  
  public ServerBossEvent(UUID id, Component name, BossEvent.BossBarColor color, BossEvent.BossBarOverlay overlay) {
    super(id, name, color, overlay);
  }
  
  public void setProgress(float progress) {
    if (progress != this.progress) {
      super.setProgress(progress);
      setDirty();
      broadcast(ClientboundBossEventPacket::createUpdateProgressPacket);
    } 
  }
  
  public void setColor(BossEvent.BossBarColor color) {
    if (color != this.color) {
      super.setColor(color);
      setDirty();
      broadcast(ClientboundBossEventPacket::createUpdateStylePacket);
    } 
  }
  
  public void setOverlay(BossEvent.BossBarOverlay overlay) {
    if (overlay != this.overlay) {
      super.setOverlay(overlay);
      setDirty();
      broadcast(ClientboundBossEventPacket::createUpdateStylePacket);
    } 
  }
  
  public BossEvent setDarkenScreen(boolean darkenScreen) {
    if (darkenScreen != this.darkenScreen) {
      super.setDarkenScreen(darkenScreen);
      setDirty();
      broadcast(ClientboundBossEventPacket::createUpdatePropertiesPacket);
    } 
    return this;
  }
  
  public BossEvent setPlayBossMusic(boolean playBossMusic) {
    if (playBossMusic != this.playBossMusic) {
      super.setPlayBossMusic(playBossMusic);
      setDirty();
      broadcast(ClientboundBossEventPacket::createUpdatePropertiesPacket);
    } 
    return this;
  }
  
  public BossEvent setCreateWorldFog(boolean createWorldFog) {
    if (createWorldFog != this.createWorldFog) {
      super.setCreateWorldFog(createWorldFog);
      setDirty();
      broadcast(ClientboundBossEventPacket::createUpdatePropertiesPacket);
    } 
    return this;
  }
  
  public void setName(Component name) {
    if (!Objects.equal(name, this.name)) {
      super.setName(name);
      setDirty();
      broadcast(ClientboundBossEventPacket::createUpdateNamePacket);
    } 
  }
  
  private void broadcast(Function<BossEvent, ClientboundBossEventPacket> factory) {
    if (this.visible) {
      ClientboundBossEventPacket packet = factory.apply(this);
      for (ServerPlayer player : this.players)
        player.connection.send(packet); 
    } 
  }
  
  public void addPlayer(ServerPlayer player) {
    if (this.players.add(player) && this.visible)
      player.connection.send(ClientboundBossEventPacket.createAddPacket(this)); 
  }
  
  public void removePlayer(ServerPlayer player) {
    if (this.players.remove(player) && this.visible)
      player.connection.send(ClientboundBossEventPacket.createRemovePacket(getId())); 
  }
  
  public void removeAllPlayers() {
    if (!this.players.isEmpty())
      for (ServerPlayer player : (Iterable<ServerPlayer>)Lists.newArrayList(this.players))
        removePlayer(player);  
  }
  
  public boolean isVisible() {
    return this.visible;
  }
  
  public void setVisible(boolean visible) {
    if (visible != this.visible) {
      this.visible = visible;
      setDirty();
      for (ServerPlayer player : this.players)
        player.connection.send(visible ? ClientboundBossEventPacket.createAddPacket(this) : ClientboundBossEventPacket.createRemovePacket(getId())); 
    } 
  }
  
  public Collection<ServerPlayer> getPlayers() {
    return this.unmodifiablePlayers;
  }
  
  protected void setDirty() {}
}
