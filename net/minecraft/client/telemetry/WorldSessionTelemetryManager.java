package net.minecraft.client.telemetry;

import java.time.Duration;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.telemetry.events.PerformanceMetricsEvent;
import net.minecraft.client.telemetry.events.WorldLoadEvent;
import net.minecraft.client.telemetry.events.WorldLoadTimesEvent;
import net.minecraft.client.telemetry.events.WorldUnloadEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

public class WorldSessionTelemetryManager {
  private final UUID worldSessionId = UUID.randomUUID();
  
  private final TelemetryEventSender eventSender;
  
  private final WorldLoadEvent worldLoadEvent;
  
  private final WorldUnloadEvent worldUnloadEvent;
  
  private final PerformanceMetricsEvent performanceMetricsEvent;
  
  private final WorldLoadTimesEvent worldLoadTimesEvent;
  
  public WorldSessionTelemetryManager(TelemetryEventSender eventSender, boolean newWorld, Duration worldLoadDuration, String minigameName) {
    this.worldUnloadEvent = new WorldUnloadEvent();
    this.worldLoadEvent = new WorldLoadEvent(minigameName);
    this.performanceMetricsEvent = new PerformanceMetricsEvent();
    this.worldLoadTimesEvent = new WorldLoadTimesEvent(newWorld, worldLoadDuration);
    this.eventSender = eventSender.decorate(properties -> {
          this.worldLoadEvent.addProperties(properties);
          properties.put(TelemetryProperty.WORLD_SESSION_ID, this.worldSessionId);
        });
  }
  
  public void tick() {
    this.performanceMetricsEvent.tick(this.eventSender);
  }
  
  public void onPlayerInfoReceived(GameType type, boolean hardcore) {
    this.worldLoadEvent.setGameMode(type, hardcore);
    this.worldUnloadEvent.onPlayerInfoReceived();
    worldSessionStart();
  }
  
  public void onServerBrandReceived(String serverBrand) {
    this.worldLoadEvent.setServerBrand(serverBrand);
    worldSessionStart();
  }
  
  public void setTime(long gameTime) {
    this.worldUnloadEvent.setTime(gameTime);
  }
  
  public void worldSessionStart() {
    if (this.worldLoadEvent.send(this.eventSender)) {
      this.worldLoadTimesEvent.send(this.eventSender);
      this.performanceMetricsEvent.start();
    } 
  }
  
  public void onDisconnect() {
    this.worldLoadEvent.send(this.eventSender);
    this.performanceMetricsEvent.stop();
    this.worldUnloadEvent.send(this.eventSender);
  }
  
  public void onAdvancementDone(Level level, AdvancementHolder holder) {
    Identifier advancementId = holder.id();
    if (holder.value().sendsTelemetryEvent() && "minecraft".equals(advancementId.getNamespace())) {
      long gameTime = level.getGameTime();
      this.eventSender.send(TelemetryEventType.ADVANCEMENT_MADE, properties -> {
            properties.put(TelemetryProperty.ADVANCEMENT_ID, advancementId.toString());
            properties.put(TelemetryProperty.ADVANCEMENT_GAME_TIME, Long.valueOf(gameTime));
          });
    } 
  }
}
