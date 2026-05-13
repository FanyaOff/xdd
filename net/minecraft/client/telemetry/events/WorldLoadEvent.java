package net.minecraft.client.telemetry.events;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.telemetry.TelemetryEventSender;
import net.minecraft.client.telemetry.TelemetryEventType;
import net.minecraft.client.telemetry.TelemetryProperty;
import net.minecraft.client.telemetry.TelemetryPropertyMap;
import net.minecraft.world.level.GameType;

public class WorldLoadEvent {
  private boolean eventSent;
  
  private TelemetryProperty.GameMode gameMode;
  
  private String serverBrand;
  
  private final String minigameName;
  
  public WorldLoadEvent(String minigameName) {
    this.minigameName = minigameName;
  }
  
  public void addProperties(TelemetryPropertyMap.Builder properties) {
    if (this.serverBrand != null)
      properties.put(TelemetryProperty.SERVER_MODDED, Boolean.valueOf(!this.serverBrand.equals("vanilla"))); 
    properties.put(TelemetryProperty.SERVER_TYPE, getServerType());
  }
  
  private TelemetryProperty.ServerType getServerType() {
    ServerData server = Minecraft.getInstance().getCurrentServer();
    if (server != null && server.isRealm())
      return TelemetryProperty.ServerType.REALM; 
    if (Minecraft.getInstance().hasSingleplayerServer())
      return TelemetryProperty.ServerType.LOCAL; 
    return TelemetryProperty.ServerType.OTHER;
  }
  
  public boolean send(TelemetryEventSender eventSender) {
    if (this.eventSent || this.gameMode == null || this.serverBrand == null)
      return false; 
    this.eventSent = true;
    eventSender.send(TelemetryEventType.WORLD_LOADED, properties -> {
          properties.put(TelemetryProperty.GAME_MODE, this.gameMode);
          if (this.minigameName != null)
            properties.put(TelemetryProperty.REALMS_MAP_CONTENT, this.minigameName); 
        });
    return true;
  }
  
  public void setGameMode(GameType type, boolean hardcore) {
    assert false : "Decompilation failed at line #58 -> offsets [0, 81]";
    assert false : "Decompilation failed at line #59 -> offsets [50]";
    assert false : "Decompilation failed at line #60 -> offsets [66]";
    assert false : "Decompilation failed at line #61 -> offsets [72]";
    assert false : "Decompilation failed at line #62 -> offsets [78]";
    assert false : "Decompilation failed at line #64 -> offsets [84]";
  }
  
  public void setServerBrand(String serverBrand) {
    this.serverBrand = serverBrand;
  }
}
